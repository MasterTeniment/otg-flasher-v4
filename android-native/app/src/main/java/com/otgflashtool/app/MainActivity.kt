package com.otgflashtool.app

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.otgflashtool.app.i18n.AppLanguage
import com.otgflashtool.app.i18n.AppStrings
import com.otgflashtool.app.i18n.UiStrings
import com.otgflashtool.app.i18n.rtStringsFor
import com.otgflashtool.app.protocol.AdbProtocol
import com.otgflashtool.app.protocol.BrandFirmwareStep
import com.otgflashtool.app.protocol.BrandFlashProfile
import com.otgflashtool.app.protocol.BrandPackageInspectResult
import com.otgflashtool.app.protocol.DownloadModeAbSlot
import com.otgflashtool.app.protocol.DownloadModeFlashOptions
import com.otgflashtool.app.protocol.DownloadModeProtocol
import com.otgflashtool.app.protocol.DownloadModeRebootMode
import com.otgflashtool.app.protocol.DownloadModeSlotInput
import com.otgflashtool.app.protocol.FastbootDeviceInfo
import com.otgflashtool.app.protocol.FastbootProtocol
import com.otgflashtool.app.protocol.HuaweiFastbootDeviceInfo
import com.otgflashtool.app.protocol.HuaweiHonorProtocol
import com.otgflashtool.app.protocol.HuaweiUpdatePartitionEntry
import com.otgflashtool.app.protocol.LowLevelChipsetProbeResult
import com.otgflashtool.app.protocol.PitEntry
import com.otgflashtool.app.protocol.SamsungAtDeviceInfo
import com.otgflashtool.app.protocol.SamsungAtModemProtocol
import com.otgflashtool.app.protocol.ScannedPartitionItem
import com.otgflashtool.app.protocol.UniversalBrandProtocol
import com.otgflashtool.app.root.MultiFlashQueueItem
import com.otgflashtool.app.root.MultiFlashTargetMode
import com.otgflashtool.app.root.PostQueueRebootAction
import com.otgflashtool.app.root.QueueItemType
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.root.RootStatusInfo
import com.otgflashtool.app.service.FlashForegroundService
import com.otgflashtool.app.shizuku.ShizukuEngine
import com.otgflashtool.app.shizuku.ShizukuStatusInfo
import com.otgflashtool.app.tools.AppManagerAndKnoxEngine
import com.otgflashtool.app.tools.AppOperationMode
import com.otgflashtool.app.tools.BootloopDiagnosisResult
import com.otgflashtool.app.tools.ChipsetUnbrickEngine
import com.otgflashtool.app.tools.CustomRomRecoveryEngine
import com.otgflashtool.app.tools.DeviceSpecProfile
import com.otgflashtool.app.tools.DiagnosticsAndMacrosEngine
import com.otgflashtool.app.tools.DiscoveredPeer
import com.otgflashtool.app.tools.DownloadableArtifact
import com.otgflashtool.app.tools.DownloadedLibraryItem
import com.otgflashtool.app.tools.ExtractedBootTarResult
import com.otgflashtool.app.tools.FirmwareLibraryEngine
import com.otgflashtool.app.tools.FileChecksumReport
import com.otgflashtool.app.tools.HostRootRestoreProbe
import com.otgflashtool.app.tools.HybridCapabilitySnapshot
import com.otgflashtool.app.tools.HybridPowerTarget
import com.otgflashtool.app.tools.HybridRecoveryEngine
import com.otgflashtool.app.tools.HybridTargetScope
import com.otgflashtool.app.tools.InAppBridgeAction
import com.otgflashtool.app.tools.InstalledPackageItem
import com.otgflashtool.app.tools.KnoxDiagnosticReport
import com.otgflashtool.app.tools.LibraryArtifactCategory
import com.otgflashtool.app.tools.MagiskModuleEntry
import com.otgflashtool.app.tools.MtkScatterPartition
import com.otgflashtool.app.tools.MultiAppToolboxEngine
import com.otgflashtool.app.tools.OnlineAvailabilityResult
import com.otgflashtool.app.tools.ParsedPackageReport
import com.otgflashtool.app.tools.PayloadDumperEngine
import com.otgflashtool.app.tools.PayloadInspectResult
import com.otgflashtool.app.tools.PayloadPartitionInfo
import com.otgflashtool.app.tools.PeerDeviceInfo
import com.otgflashtool.app.tools.PeerLinkEngine
import com.otgflashtool.app.tools.PeerReceivedFile
import com.otgflashtool.app.tools.PeerRemoteRebootTarget
import com.otgflashtool.app.tools.RawProgramStep
import com.otgflashtool.app.tools.RepairToolCategory
import com.otgflashtool.app.tools.RepairToolkitCatalog
import com.otgflashtool.app.tools.BuildPropEngine
import com.otgflashtool.app.tools.BuildPropEntry
import com.otgflashtool.app.tools.BuildPropSource
import com.otgflashtool.app.tools.DiscoveredPatchFile
import com.otgflashtool.app.tools.PatchFinderEngine
import com.otgflashtool.app.tools.SamsungCscEngine
import com.otgflashtool.app.tools.SamsungRootCscReport
import com.otgflashtool.app.tools.SamsungShellCscReport
import com.otgflashtool.app.tools.StockPackageInspectSummary
import com.otgflashtool.app.tools.StockRestoreAndPatchEngine
import com.otgflashtool.app.tools.TerminalEmulatorEngine
import com.otgflashtool.app.tools.TerminalLine
import com.otgflashtool.app.tools.TerminalLineKind
import com.otgflashtool.app.tools.TerminalMacro
import com.otgflashtool.app.tools.TerminalSessionState
import com.otgflashtool.app.tools.TerminalTransportMode
import com.otgflashtool.app.tools.UnisocPacEntry
import com.otgflashtool.app.tools.VitalBackupSummary
import com.otgflashtool.app.ui.AntiImeiVitalBackupCard
import com.otgflashtool.app.ui.BeginnerZeroToHundredSection
import com.otgflashtool.app.ui.BootloopAnalyzerCard
import com.otgflashtool.app.ui.ChipsetUnbrickCard
import com.otgflashtool.app.ui.DriverCoreUpdaterCard
import com.otgflashtool.app.ui.FirmwareParsersAndChecksumsCard
import com.otgflashtool.app.ui.HuaweiServiceCard
import com.otgflashtool.app.ui.KeepAliveInlineSwitch
import com.otgflashtool.app.ui.KnoxSpooferCard
import com.otgflashtool.app.ui.MultiBrandFlasherCard
import com.otgflashtool.app.ui.OtgLiveMonitorAndEcosystemSection
import com.otgflashtool.app.ui.PayloadDumperCard
import com.otgflashtool.app.ui.PeerLinkSection
import com.otgflashtool.app.ui.ProTargetScopeCard
import com.otgflashtool.app.ui.RecoveryAndRomFinderSection
import com.otgflashtool.app.ui.RootAndToolkitTab
import com.otgflashtool.app.ui.SamsungZeroRootCscCard
import com.otgflashtool.app.ui.ShopDiagnosticsCard
import com.otgflashtool.app.ui.SplitApkAndDebloaterCard
import com.otgflashtool.app.ui.StockSlotSummary
import com.otgflashtool.app.ui.SubSectionButton
import com.otgflashtool.app.ui.TerminalEmulatorSection
import com.otgflashtool.app.ui.repairBoxesDirectoryItems
import com.otgflashtool.app.usb.DetectedProtocol
import com.otgflashtool.app.usb.DriverCorePcPackage
import com.otgflashtool.app.usb.DriverCoreSnapshot
import com.otgflashtool.app.usb.DriverCoreState
import com.otgflashtool.app.usb.DriverCoreUpdaterEngine
import com.otgflashtool.app.usb.NativeUsbCore
import com.otgflashtool.app.usb.UsbBinding
import com.otgflashtool.app.util.BugReportBuilder
import com.otgflashtool.app.util.DeviceSpecsCollector
import com.otgflashtool.app.util.SafTreeBrowser
import com.otgflashtool.app.util.SafTreeFileEntry
import com.otgflashtool.app.util.UpdateCheckResult
import com.otgflashtool.app.util.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CancellationException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

private const val ACTION_USB_PERMISSION = "com.otgflashtool.app.USB_PERMISSION"
private const val PREFS_NAME = "otg_flashtool_prefs"
private const val KEY_DISCLAIMER_ACCEPTED = "disclaimer_accepted_v1"
private const val KEY_LANGUAGE = "app_language_code"
private const val KEY_LANGUAGE_CHOSEN = "app_language_chosen"
private const val KEY_AUTO_CHECK_UPDATES = "auto_check_updates"
private const val KEY_ROOT_OPT_IN = "root_opt_in_enabled_v1"
private const val KEY_NOTIF_PROMPTED = "notif_prompted_v1"
private const val KEY_LAST_CRASH_TRACE = "last_crash_trace_v1"
private const val GITHUB_REPO_URL = "https://github.com/MasterTeniment/otg-flasher-v4"
private const val GITHUB_RELEASES_URL = "https://github.com/MasterTeniment/otg-flasher-v4/releases"
private const val GITHUB_ISSUES_URL = "https://github.com/MasterTeniment/otg-flasher-v4/issues/new"
private const val YOUTUBE_URL = "https://youtube.com/@teniment?si=7e8G_RFO-C4ffA--"
private const val INSTAGRAM_URL = "https://www.instagram.com/tenimenttech?fqnt=MXV6MzltMmZ6eWlyYw=="
private const val FACEBOOK_URL = "https://www.facebook.com/share/1A6BybCG6b/"
private const val TELEGRAM_URL = "https://t.me/TenimentApps"
private const val MAGISK_RELEASES_URL = "https://github.com/topjohnwu/Magisk/releases/latest"
private const val SHIZUKU_DOWNLOAD_URL = "https://shizuku.rikka.app/download/"
private const val DEVELOPER_EMAIL = "masterteniment@gmail.com"
private const val APP_VERSION_LABEL = "v4.3.8"

private data class LogLineItem(
    val id: Long,
    val text: String
)

private data class AttachedUsbSummary(
    val device: UsbDevice,
    val description: String,
    val protocol: DetectedProtocol,
    val driverLabel: String
)

data class PickedFile(
    val uri: Uri,
    val name: String,
    val size: Long,
    val enabled: Boolean = true
)

private data class FirmwareSlotMeta(
    val key: String,
    val accent: Color
)

private val FIRMWARE_SLOTS = listOf(
    FirmwareSlotMeta("BL", Color(0xFF60A5FA)),
    FirmwareSlotMeta("AP", Color(0xFF34D399)),
    FirmwareSlotMeta("CP", Color(0xFFFBBF24)),
    FirmwareSlotMeta("CSC", Color(0xFFC084FC)),
    FirmwareSlotMeta("UMS", Color(0xFFF472B6))
)

class MainActivity : ComponentActivity() {
    private var usbManager: UsbManager? = null
    private val logs = mutableStateListOf<LogLineItem>()
    private val logSeq = AtomicLong(0L)
    private val pendingLogs = ConcurrentLinkedQueue<LogLineItem>()
    private val logFlushScheduled = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgIoExecutor = Executors.newSingleThreadExecutor()
    private val attachedDevices = mutableStateListOf<UsbDevice>()
    private val attachedDeviceSummaries = mutableStateListOf<AttachedUsbSummary>()
    private var activeBinding by mutableStateOf<UsbBinding?>(null)
    private var activeAdb by mutableStateOf<AdbProtocol?>(null)
    private var activeDownloadMode by mutableStateOf<DownloadModeProtocol?>(null)
    private var activeFastboot by mutableStateOf<FastbootProtocol?>(null)
    private var activeAtModem by mutableStateOf<SamsungAtModemProtocol?>(null)
    private var samAtInfo by mutableStateOf<SamsungAtDeviceInfo?>(null)
    private var shellCscReport by mutableStateOf<SamsungShellCscReport?>(null)
    private var fastbootInfo by mutableStateOf<FastbootDeviceInfo?>(null)
    private var lowLevelProbeResult by mutableStateOf<LowLevelChipsetProbeResult?>(null)
    private var lastTargetSpecLines by mutableStateOf<List<String>>(emptyList())
    private var lastTargetSpecHeader by mutableStateOf("")
    private var lastTargetSpecTimestamp by mutableStateOf("")
    private var pitEntries by mutableStateOf<List<PitEntry>>(emptyList())
    private var statusMessage by mutableStateOf("")
    private var isStatusError by mutableStateOf(false)
    private var isBusy by mutableStateOf(false)
    @Volatile
    private var isConnectingUsb: Boolean = false
    @Volatile
    private var connectingDeviceId: Int = -1
    private val usbConnectEpoch = AtomicInteger(0)
    @Volatile
    private var operationCancelled: Boolean = false
    private var cancelRequestedUi by mutableStateOf(false)
    private var progressFraction by mutableFloatStateOf(0f)
    private var progressLabel by mutableStateOf("")
    private var hasUsbHostFeature by mutableStateOf(true)

    private var currentLanguage by mutableStateOf(AppLanguage.FA)
    private var langAlreadyChosen by mutableStateOf(false)
    private var showLanguagePickerDialog by mutableStateOf(false)
    private var showDisclaimerDialog by mutableStateOf(false)
    private var disclaimerAlreadyAccepted by mutableStateOf(false)
    private var wirelessHost by mutableStateOf(DownloadModeProtocol.DEFAULT_WIRELESS_HOST)
    private var wirelessPort by mutableStateOf(DownloadModeProtocol.DEFAULT_WIRELESS_PORT.toString())
    private var showWirelessPanel by mutableStateOf(false)
    private val multiTargetStatuses = mutableStateMapOf<String, String>()
    private var adbModeState by mutableStateOf("")
    private var selectedTab by mutableIntStateOf(0)
    private var flashSubTab by mutableIntStateOf(0)
    private var adbToolsSubTab by mutableIntStateOf(0)
    private var rootToolkitSubTab by mutableIntStateOf(0)
    private var autoCheckUpdates by mutableStateOf(true)
    private var updateCheckResult by mutableStateOf<UpdateCheckResult?>(null)
    private var updateCheckError by mutableStateOf<String?>(null)
    private var isCheckingUpdate by mutableStateOf(false)
    private var showBugReportDialog by mutableStateOf(false)
    private var bugReportNote by mutableStateOf("")
    private var lastCrashTraceState by mutableStateOf<String?>(null)
    private var showCrashDialog by mutableStateOf(false)
    private var rootStatusState by mutableStateOf(RootStatusInfo())
    private var shizukuStatusState by mutableStateOf(ShizukuStatusInfo())
    private var shizukuShellOutput by mutableStateOf("")
    private var peerLinkServerRef: PeerLinkEngine.PeerLinkServer? = null
    private var driverCoreSnapshot by mutableStateOf<DriverCoreSnapshot?>(null)
    private var isCheckingDriverCores by mutableStateOf(false)
    private var updatingDriverCoreId by mutableStateOf<String?>(null)
    private var downloadingDriverPkgId by mutableStateOf<String?>(null)
    private var driverDownloadProgress by mutableFloatStateOf(0f)
    private var driverCoreStatusNote by mutableStateOf<String?>(null)
    private var driverCoreStatusError by mutableStateOf(false)
    private var driverCoreCheckSource by mutableStateOf<String?>(null)
    private var focusDriverCoresRequest by mutableIntStateOf(0)

    private val timeFormatLock = Any()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    private fun formatTimestamp(): String = synchronized(timeFormatLock) {
        timeFormat.format(Date())
    }

    private fun installCrashReporter() {
        val currentDefault = Thread.getDefaultUncaughtExceptionHandler()
        if (currentDefault is CrashSavingExceptionHandler) return
        Thread.setDefaultUncaughtExceptionHandler(
            CrashSavingExceptionHandler(applicationContext, currentDefault)
        )
    }

    private class CrashSavingExceptionHandler(
        private val appContext: Context,
        private val previousHandler: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            runCatching {
                val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val hostSpecs = DeviceSpecsCollector.collectHostSpecs(appContext)
                val report = buildString {
                    appendLine("Version: $APP_VERSION_LABEL")
                    appendLine("Time: $ts · Thread: ${thread.name}")
                    hostSpecs.forEach { appendLine(it) }
                    appendLine()
                    appendLine(throwable.stackTraceToString().take(8000))
                }
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH_TRACE, report)
                    .commit()
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun strings(): UiStrings = AppStrings.of(currentLanguage)

    private fun resetOperationCancellation() {
        operationCancelled = false
        cancelRequestedUi = false
    }

    private fun requestOperationCancellation() {
        operationCancelled = true
        cancelRequestedUi = true
        progressLabel = strings().cancellingLabel
        addLog("درخواست لغو ایمن عملیات توسط کاربر ثبت شد...")
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_PERMISSION -> {
                    val device = extractUsbDevice(intent)
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    if (granted && device != null) {
                        addLog("USB Host permission granted: ${NativeUsbCore.describeDevice(device)}")
                        connectToDevice(device)
                    } else {
                        addLog("USB permission denied by user.")
                        isStatusError = true
                        statusMessage = strings().usbPermDenied
                    }
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device = extractUsbDevice(intent)
                    refreshUsbDevices()
                    if (device != null) {
                        val alreadyBound = activeBinding?.device?.deviceId == device.deviceId
                        val alreadyConnecting = isConnectingUsb && connectingDeviceId == device.deviceId
                        if (alreadyBound || alreadyConnecting) {
                            addLog("External USB device attached (session already active): ${NativeUsbCore.describeDevice(device)}")
                        } else {
                            val desc = NativeUsbCore.describeDevice(device)
                            val proto = NativeUsbCore.detectProtocol(device)
                            addLog("External USB device attached: $desc [$proto]")
                            if (proto == DetectedProtocol.USB_MASS_STORAGE) {
                                addLog("فلش مموری USB شناسایی شد ($desc) — کابل OTG سالم است ✅ (درایور سیستمی usb-storage برای دسترسی SAF فعال نگه داشته شد)")
                                if (activeBinding == null && activeDownloadMode == null && activeAdb == null) {
                                    isStatusError = false
                                    statusMessage = strings().usbMassStorageStatus(desc)
                                }
                            } else {
                                requestPermissionAndConnect(device)
                            }
                        }
                    }
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val device = extractUsbDevice(intent)
                    val matchedActive = device != null && activeBinding?.device?.deviceId == device.deviceId
                    val matchedPending = device != null && isConnectingUsb && connectingDeviceId == device.deviceId
                    if (matchedActive || matchedPending) {
                        operationCancelled = true
                        disconnectActive(asyncClose = true)
                        addLog("USB cable disconnected.")
                    }
                    refreshUsbDevices()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installCrashReporter()
        super.onCreate(savedInstanceState)
        runCatching { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        usbManager = runCatching { getSystemService(Context.USB_SERVICE) as? UsbManager }.getOrNull()
        hasUsbHostFeature = runCatching {
            packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        }.getOrDefault(false)

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentLanguage = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, "fa"))
        val langChosen = prefs.getBoolean(KEY_LANGUAGE_CHOSEN, false)
        langAlreadyChosen = langChosen
        disclaimerAlreadyAccepted = prefs.getBoolean(KEY_DISCLAIMER_ACCEPTED, false)
        autoCheckUpdates = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true)
        val savedRootOptIn = prefs.getBoolean(KEY_ROOT_OPT_IN, false)
        // Strictly opt-in: NEVER run `su` or request Shizuku on launch; only passive status check.
        rootStatusState = RootStatusInfo(optInEnabled = savedRootOptIn, checked = false, isGranted = false)
        shizukuStatusState = ShizukuEngine.readPassiveStatus(this)
        ShizukuEngine.initListeners(
            onStatusChanged = {
                runOnUiThread {
                    val updated = ShizukuEngine.readPassiveStatus(this@MainActivity)
                    shizukuStatusState = updated
                    if (updated.isReady && !updated.serviceBound) {
                        Thread {
                            val full = ShizukuEngine.probeAndPopulate(this@MainActivity) { addLog(it) }
                            runOnUiThread { shizukuStatusState = full }
                        }.start()
                    }
                }
            },
            onPermissionResult = { granted ->
                runOnUiThread {
                    if (granted) {
                        addLog("مجوز Shizuku صادر شد ✅ — در حال اتصال UserService...")
                        Thread {
                            val full = ShizukuEngine.probeAndPopulate(this@MainActivity) { addLog(it) }
                            runOnUiThread {
                                shizukuStatusState = full
                                isStatusError = false
                                statusMessage = if (full.isRootMode) {
                                    "Shizuku Root/Sui (uid=0) آماده شد ✅"
                                } else {
                                    "Shizuku ADB Shell (uid=${full.serverUid}) آماده شد ✅"
                                }
                            }
                        }.start()
                    } else {
                        shizukuStatusState = ShizukuEngine.readPassiveStatus(this@MainActivity)
                        addLog("مجوز Shizuku توسط کاربر رد شد.")
                        isStatusError = true
                        statusMessage = "Shizuku permission denied"
                    }
                }
            }
        )
        val savedCrashTrace = prefs.getString(KEY_LAST_CRASH_TRACE, null)?.takeIf { it.isNotBlank() }
        if (savedCrashTrace != null) {
            lastCrashTraceState = savedCrashTrace
            showCrashDialog = true
        }

        // First launch order: 1) Ask Language (14 world languages) -> 2) Show Safety Disclaimer in chosen language
        if (!langChosen) {
            showLanguagePickerDialog = true
            showDisclaimerDialog = false
        } else {
            showLanguagePickerDialog = false
            showDisclaimerDialog = !disclaimerAlreadyAccepted
        }

        statusMessage = strings().usbReadyDefault

        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        val registered = runCatching {
            ContextCompat.registerReceiver(this, usbReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }.isSuccess
        if (!registered) {
            runCatching {
                ContextCompat.registerReceiver(this, usbReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
            }.onFailure { err ->
                addLog("Warning: USB receiver registration fallback failed (${err.message}).")
            }
        }

        if (savedCrashTrace != null) {
            addLog("⚠️ گزارش خطای اجرای قبلی بازیابی شد (در پنجره بازیابی قابل کپی و ارسال است).")
        }
        addLog("OTG FlashTool $APP_VERSION_LABEL ready (USB Host API · SAF · ForegroundService · Loke v2/v3 · ADB/Fastboot).")
        bgIoExecutor.execute {
            val loadedCores = DriverCoreUpdaterEngine.loadInstalledSnapshotAndApply(applicationContext)
            mainHandler.post {
                if (!isDestroyed) driverCoreSnapshot = loadedCores
            }
            addLog("USB Driver Cores loaded: ${loadedCores.cores.size} cores · ${loadedCores.activeRuleCount} VID:PID rules (v${loadedCores.installedManifestVersion}).")
            val specs = DeviceSpecsCollector.collectHostSpecs(applicationContext, hasUsbHostFeature)
            specs.forEach { specLine -> addLog("Spec | $specLine") }
        }
        refreshUsbDevices()

        extractUsbDevice(intent)?.let { attached ->
            requestPermissionAndConnect(attached)
        }

        val scheme = darkColorScheme(
            primary = Color(0xFF3B82F6),
            onPrimary = Color.White,
            secondary = Color(0xFF10B981),
            background = Color(0xFF090D16),
            surface = Color(0xFF111827),
            surfaceVariant = Color(0xFF1E293B),
            onBackground = Color(0xFFF1F5F9),
            onSurface = Color(0xFFF1F5F9),
            error = Color(0xFFEF4444)
        )

        setContent {
            val dir = if (currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            MaterialTheme(colorScheme = scheme) {
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    OtgFlashToolApp(s = AppStrings.of(currentLanguage))
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        refreshUsbDevices()
        val device = extractUsbDevice(intent)
        if (device != null) {
            val alreadyBound = activeBinding?.device?.deviceId == device.deviceId
            val alreadyConnecting = isConnectingUsb && connectingDeviceId == device.deviceId
            if (!alreadyBound && !alreadyConnecting) {
                requestPermissionAndConnect(device)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUsbDevices()
        bgIoExecutor.execute {
            val status = ShizukuEngine.readPassiveStatus(applicationContext)
            mainHandler.post {
                if (!isDestroyed) shizukuStatusState = status
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { bgIoExecutor.shutdownNow() }
        runCatching { peerLinkServerRef?.stop() }
        peerLinkServerRef = null
        ShizukuEngine.releaseListeners()
        FlashForegroundService.stop(this)
        try {
            unregisterReceiver(usbReceiver)
        } catch (_: Exception) {
        }
        disconnectActive(asyncClose = false)
    }

    private fun setAppLanguage(lang: AppLanguage, markInitialChosen: Boolean = true) {
        currentLanguage = lang
        val editor = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        editor.putString(KEY_LANGUAGE, lang.code)
        if (markInitialChosen) {
            editor.putBoolean(KEY_LANGUAGE_CHOSEN, true)
            langAlreadyChosen = true
        }
        editor.apply()
        if (activeBinding == null && activeDownloadMode == null && activeAdb == null) {
            refreshUsbDevices()
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun openDialerCode(code: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(code))))
        }.onFailure { err ->
            addLog("Dialer launch failed ($code): ${err.message}")
        }
    }

    private fun openEmailSupport() {
        runCatching {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DEVELOPER_EMAIL")))
        }
    }

    private fun persistAutoCheckUpdates(enabled: Boolean) {
        autoCheckUpdates = enabled
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_CHECK_UPDATES, enabled)
            .apply()
    }

    private fun toggleRootOptIn(enabled: Boolean) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ROOT_OPT_IN, enabled)
            .apply()
        if (!enabled) {
            rootStatusState = RootStatusInfo(optInEnabled = false, checked = false, isGranted = false)
            addLog("دسترسی اختیاری روت غیرفعال شد.")
        } else {
            rootStatusState = rootStatusState.copy(optInEnabled = true, checked = false, errorDetail = "")
            addLog("دسترسی اختیاری روت فعال شد؛ بررسی مجوز su...")
            probeRootAccessAsync()
        }
    }

    private fun probeRootAccessAsync() {
        if (!rootStatusState.optInEnabled) return
        Thread {
            val probed = RootEngine.probeRootStatus(true) { msg -> addLog(msg) }
            runOnUiThread {
                rootStatusState = probed
                if (probed.isGranted) {
                    isStatusError = false
                    statusMessage = "Root ${probed.suManager} (${probed.suVersion}) فعال شد ✅"
                } else {
                    isStatusError = true
                    statusMessage = probed.errorDetail.ifBlank { "مجوز Root تایید نشد" }
                }
            }
        }.start()
    }

    private fun requestOrProbeShizuku() {
        val res = ShizukuEngine.requestShizukuPermission(this)
        when (res) {
            "ALREADY_GRANTED" -> {
                addLog("در حال اتصال و بررسی سرویس Shizuku...")
                Thread {
                    val full = ShizukuEngine.probeAndPopulate(this) { addLog(it) }
                    runOnUiThread {
                        shizukuStatusState = full
                        isStatusError = !full.isReady
                        statusMessage = when {
                            full.isRootMode -> "Shizuku Root/Sui (uid=0) آماده است ✅"
                            full.isReady -> "Shizuku ADB Shell (uid=${full.serverUid}) آماده است ✅"
                            else -> full.errorDetail.ifBlank { "Shizuku service error" }
                        }
                    }
                }.start()
            }
            "REQUESTED" -> {
                addLog("پنجره تایید مجوز Shizuku باز شد...")
                isStatusError = false
                statusMessage = "لطفاً در پنجره Shizuku گزینه Allow all the time را بزنید"
            }
            "NOT_RUNNING" -> {
                shizukuStatusState = ShizukuEngine.readPassiveStatus(this)
                isStatusError = true
                statusMessage = if (shizukuStatusState.managerInstalled) {
                    "سرویس Shizuku هنوز Start نشده است؛ ابتدا داخل اپ Shizuku آن را Start کنید."
                } else {
                    "برنامه Shizuku / Sui روی این گوشی نصب یا فعال نیست."
                }
                addLog(statusMessage)
            }
            else -> {
                shizukuStatusState = ShizukuEngine.readPassiveStatus(this)
                isStatusError = true
                statusMessage = "Shizuku status: $res"
                addLog(statusMessage)
            }
        }
    }

    private fun openShizukuAppOrWebsite() {
        val launchIntent = runCatching {
            packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        }.getOrNull()
        if (launchIntent != null) {
            runCatching { startActivity(launchIntent) }
        } else {
            openExternalUrl(SHIZUKU_DOWNLOAD_URL)
        }
    }

    private fun runUpdateCheck(quiet: Boolean = false) {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        if (!quiet) {
            updateCheckError = null
        }
        Thread {
            try {
                val res = UpdateChecker.checkLatestRelease(APP_VERSION_LABEL)
                runOnUiThread {
                    updateCheckResult = res
                    updateCheckError = null
                    if (!quiet) {
                        addLog("Update check: current=${res.currentVersion}, latest=${res.latestTag}, updateAvailable=${res.isUpdateAvailable}")
                    }
                }
            } catch (t: Throwable) {
                val msg = t.message ?: t::class.java.simpleName
                runOnUiThread {
                    if (!quiet) {
                        updateCheckError = msg
                        addLog("Update check failed: $msg")
                    }
                }
            } finally {
                runOnUiThread { isCheckingUpdate = false }
            }
        }.start()
    }

    private fun runDriverCoreUpdateCheck(quiet: Boolean = false) {
        if (isCheckingDriverCores) return
        isCheckingDriverCores = true
        if (!quiet) {
            driverCoreStatusNote = if (currentLanguage.isRtl) {
                "در حال بررسی آنلاین هسته‌های درایور از گیت‌هاب..."
            } else {
                "Checking online USB driver core manifest..."
            }
            driverCoreStatusError = false
        }
        bgIoExecutor.execute {
            try {
                val baseSnap = driverCoreSnapshot
                    ?: DriverCoreUpdaterEngine.loadInstalledSnapshotAndApply(applicationContext)
                val res = DriverCoreUpdaterEngine.checkForDriverCoreUpdates(applicationContext, baseSnap)
                val isRtlNow = currentLanguage.isRtl
                mainHandler.post {
                    if (isDestroyed) return@post
                    driverCoreSnapshot = res.snapshot
                    driverCoreCheckSource = res.sourceLabel
                    driverCoreStatusError = false
                    if (!quiet || res.outdatedCount > 0) {
                        driverCoreStatusNote = if (res.outdatedCount > 0) {
                            if (isRtlNow) {
                                "${res.outdatedCount} هسته درایور آماده آپدیت است (نسخه مانیفست v${res.remoteManifestVersion})."
                            } else {
                                "${res.outdatedCount} driver core update(s) available (manifest v${res.remoteManifestVersion})."
                            }
                        } else {
                            if (isRtlNow) {
                                "همه ${res.snapshot.cores.size} هسته درایور کاملاً به‌روز هستند (v${res.remoteManifestVersion}) ✅"
                            } else {
                                "All ${res.snapshot.cores.size} USB driver cores are up to date (v${res.remoteManifestVersion}) ✅"
                            }
                        }
                    }
                    if (!quiet || res.outdatedCount > 0) {
                        addLog("Driver core update check (${res.sourceLabel}): manifest=v${res.remoteManifestVersion}, outdated=${res.outdatedCount}")
                    }
                }
            } catch (t: Throwable) {
                val msg = t.message ?: t::class.java.simpleName
                mainHandler.post {
                    if (isDestroyed) return@post
                    if (!quiet) {
                        driverCoreStatusError = true
                        driverCoreStatusNote = if (currentLanguage.isRtl) {
                            "خطا در بررسی آپدیت هسته درایور: $msg"
                        } else {
                            "Driver core check failed: $msg"
                        }
                        addLog("Driver core update check failed: $msg")
                    }
                }
            } finally {
                mainHandler.post {
                    if (!isDestroyed) isCheckingDriverCores = false
                }
            }
        }
    }

    private fun updateDriverCoresByIds(targetIds: Set<String>, labelForLog: String) {
        if (targetIds.isEmpty() || updatingDriverCoreId != null) return
        updatingDriverCoreId = targetIds.first()
        driverCoreStatusError = false
        driverCoreStatusNote = if (currentLanguage.isRtl) {
            "در حال دانلود و اعمال هسته ($labelForLog)..."
        } else {
            "Downloading & applying core ($labelForLog)..."
        }
        bgIoExecutor.execute {
            try {
                val applied = DriverCoreUpdaterEngine.downloadAndApplyCoreUpdate(applicationContext, targetIds)
                val prevRemoteMap = driverCoreSnapshot?.cores?.associateBy { it.id }.orEmpty()
                val reconciledCores = applied.cores.map { c ->
                    val prev = prevRemoteMap[c.id]
                    c.copy(
                        remoteVersion = prev?.remoteVersion ?: c.installedVersion,
                        hasUpdate = false
                    )
                }
                val finalSnap = applied.copy(cores = reconciledCores)
                mainHandler.post {
                    if (isDestroyed) return@post
                    driverCoreSnapshot = finalSnap
                    driverCoreStatusError = false
                    driverCoreStatusNote = if (currentLanguage.isRtl) {
                        "هسته درایور ($labelForLog) با موفقیت آپدیت و فعال شد ✅ (${finalSnap.activeRuleCount} شناسه VID:PID فعال)"
                    } else {
                        "Driver core ($labelForLog) updated & applied live ✅ (${finalSnap.activeRuleCount} active VID:PID rules)"
                    }
                    addLog("Driver core updated live: $labelForLog · active rules=${finalSnap.activeRuleCount}")
                    refreshUsbDevices()
                }
            } catch (t: Throwable) {
                val msg = t.message ?: t::class.java.simpleName
                mainHandler.post {
                    if (isDestroyed) return@post
                    driverCoreStatusError = true
                    driverCoreStatusNote = if (currentLanguage.isRtl) {
                        "خطا در آپدیت هسته درایور: $msg"
                    } else {
                        "Failed to update driver core: $msg"
                    }
                    addLog("Driver core update error: $msg")
                }
            } finally {
                mainHandler.post {
                    if (!isDestroyed) updatingDriverCoreId = null
                }
            }
        }
    }

    private fun resetDriverCoresToBuiltIn() {
        if (updatingDriverCoreId != null) return
        updatingDriverCoreId = "_reset_"
        bgIoExecutor.execute {
            try {
                val restored = DriverCoreUpdaterEngine.resetToBuiltInCores(applicationContext)
                mainHandler.post {
                    if (isDestroyed) return@post
                    driverCoreSnapshot = restored
                    driverCoreStatusError = false
                    driverCoreStatusNote = if (currentLanguage.isRtl) {
                        "هسته‌های درایور به نسخه پیش‌فرض برنامه بازنشانی شدند ✅"
                    } else {
                        "USB driver cores reset to built-in defaults ✅"
                    }
                    addLog("USB driver cores reset to built-in defaults.")
                    refreshUsbDevices()
                }
            } finally {
                mainHandler.post {
                    if (!isDestroyed) updatingDriverCoreId = null
                }
            }
        }
    }

    private fun downloadOfficialPcDriverPkg(pkg: DriverCorePcPackage) {
        if (downloadingDriverPkgId != null) return
        resetOperationCancellation()
        downloadingDriverPkgId = pkg.id
        driverDownloadProgress = 0f
        driverCoreStatusError = false
        driverCoreStatusNote = if (currentLanguage.isRtl) {
            "در حال دانلود ${pkg.fileName}..."
        } else {
            "Downloading ${pkg.fileName}..."
        }
        bgIoExecutor.execute {
            try {
                val saved = DriverCoreUpdaterEngine.downloadPcDriverPackage(
                    context = applicationContext,
                    pkg = pkg,
                    onLog = { addLog(it) },
                    onProgress = { got, total ->
                        if (total > 0L) {
                            val frac = (got.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            mainHandler.post {
                                if (!isDestroyed) driverDownloadProgress = frac
                            }
                        }
                    },
                    isCancelled = { operationCancelled }
                )
                mainHandler.post {
                    if (isDestroyed) return@post
                    driverDownloadProgress = 1f
                    driverCoreStatusError = false
                    driverCoreStatusNote = if (currentLanguage.isRtl) {
                        "بسته درایور در مسیر ${saved.savedPathLabel} ذخیره شد ✅"
                    } else {
                        "Driver package saved to ${saved.savedPathLabel} ✅"
                    }
                    statusMessage = driverCoreStatusNote.orEmpty()
                    isStatusError = false
                }
            } catch (t: Throwable) {
                val msg = t.message ?: t::class.java.simpleName
                mainHandler.post {
                    if (isDestroyed) return@post
                    driverCoreStatusError = true
                    driverCoreStatusNote = if (currentLanguage.isRtl) {
                        "خطا در دانلود بسته درایور: $msg"
                    } else {
                        "Driver package download failed: $msg"
                    }
                    addLog("Driver PC package download error: $msg")
                }
            } finally {
                mainHandler.post {
                    if (!isDestroyed) {
                        downloadingDriverPkgId = null
                        driverDownloadProgress = 0f
                    }
                }
            }
        }
    }

    private fun collectTargetSpecs(): List<String> {
        val lines = mutableListOf<String>()
        activeBinding?.let { b ->
            lines.add("Active USB Session: ${b.protocol} · Driver=${b.driverProfile.driverLabel} (${b.driverProfile.vendorName} · ${NativeUsbCore.describeDevice(b.device)})")
        }
        activeDownloadMode?.let { dl ->
            val transport = if (dl.isWireless) "Wi-Fi TCP Wireless" else "USB OTG"
            lines.add("Download Mode: $transport · PIT entries=${pitEntries.size}")
        }
        activeAdb?.let { adb ->
            val transport = if (adb.isWireless) "Wi-Fi TCP" else "USB OTG"
            lines.add("ADB Mode ($transport): ${adbModeState.ifBlank { adb.adbMode }} · Banner=${adb.banner.ifBlank { "none" }}")
        }
        fastbootInfo?.let { fb ->
            fb.toSpecLines().forEach { lines.add(it) }
        }
        samAtInfo?.let { sam ->
            lines.add(
                "Samsung AT Target: model=${sam.model.ifBlank { "?" }}, pda=${sam.pdaVersion.ifBlank { "?" }}, " +
                    "csc=${sam.cscCode.ifBlank { "?" }}, group=${sam.carrierGroup.ifBlank { "?" }}, " +
                    "sn=${sam.serialNumber.ifBlank { "?" }}, preconfg=${sam.currentPreconfg.ifBlank { "?" }}"
            )
            if (sam.supportedCscs.isNotEmpty()) {
                lines.add("Samsung AT Supported CSCs (${sam.supportedCscs.size}): ${sam.supportedCscs.take(24).joinToString(", ")}")
            }
        }
        lowLevelProbeResult?.let { ll ->
            lines.add("Low-Level Chipset Probe: ${ll.headline} · ${ll.chipName} · ${ll.details.joinToString(" | ")}")
        }
        if (lastTargetSpecLines.isNotEmpty()) {
            val headerSuffix = buildString {
                if (lastTargetSpecHeader.isNotBlank()) append(" ($lastTargetSpecHeader")
                if (lastTargetSpecTimestamp.isNotBlank()) {
                    append(if (lastTargetSpecHeader.isNotBlank()) " @ $lastTargetSpecTimestamp)" else " ($lastTargetSpecTimestamp)")
                } else if (lastTargetSpecHeader.isNotBlank()) {
                    append(")")
                }
            }
            lines.add("--- Last Connected OTG Target Snapshot$headerSuffix ---")
            lastTargetSpecLines.forEach { lines.add(it) }
        }
        if (attachedDevices.isNotEmpty()) {
            attachedDevices.forEachIndexed { idx, dev ->
                val proto = NativeUsbCore.detectProtocol(dev)
                val driver = NativeUsbCore.describeDriver(dev)
                val mfg = runCatching { dev.manufacturerName.orEmpty() }.getOrDefault("")
                val prod = runCatching { dev.productName.orEmpty() }.getOrDefault("")
                val cfgCount = runCatching { dev.configurationCount }.getOrDefault(1)
                lines.add(
                    "USB[$idx]: ${NativeUsbCore.describeDevice(dev)} (mfg=$mfg, prod=$prod, " +
                        "ifaces=${dev.interfaceCount}, cfgs=$cfgCount, proto=$proto, driver=${driver.driverLabel})"
                )
            }
        }
        return lines
    }

    private fun buildAutoSpecsPreview(): String = buildString {
        appendLine("[Host Phone]")
        DeviceSpecsCollector.collectHostSpecs(this@MainActivity, hasUsbHostFeature).forEach { appendLine(it) }
        val targetLines = collectTargetSpecs()
        appendLine()
        appendLine("[Target / USB OTG]")
        if (targetLines.isEmpty()) {
            appendLine("No target USB device attached right now")
        } else {
            targetLines.forEach { appendLine(it) }
        }
    }.trimEnd()

    private fun buildDiagnosticReport(userNote: String): String {
        val attachedSummary = attachedDeviceSummaries.map { item ->
            "${item.description} [${item.protocol} · ${item.driverLabel}]"
        }
        return BugReportBuilder.buildReport(
            appVersion = APP_VERSION_LABEL,
            hostSpecs = DeviceSpecsCollector.collectHostSpecs(this, hasUsbHostFeature),
            targetSpecs = collectTargetSpecs(),
            attachedSummary = attachedSummary,
            userNote = userNote,
            logs = logs.map { it.text },
            lastCrashTrace = lastCrashTraceState.orEmpty()
        )
    }

    private fun copyTextToClipboard(label: String, text: String, toastMessage: String) {
        runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        }
        statusMessage = toastMessage
        addLog(toastMessage)
    }

    private fun sendBugReportEmail(reportText: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$DEVELOPER_EMAIL")
            putExtra(Intent.EXTRA_SUBJECT, "OTG FlashTool $APP_VERSION_LABEL Bug Report")
            putExtra(Intent.EXTRA_TEXT, reportText)
        }
        val launched = runCatching { startActivity(intent) }.isSuccess
        if (!launched) {
            copyTextToClipboard("OTG FlashTool Bug Report", reportText, strings().bugReportCopiedMsg)
        }
    }

    private fun extractUsbDevice(intent: Intent?): UsbDevice? {
        if (intent == null) return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
        }.getOrNull()
    }

    private val drainLogsRunnable: Runnable = object : Runnable {
        override fun run() {
            logFlushScheduled.set(false)
            if (isDestroyed) {
                pendingLogs.clear()
                return
            }
            val batch = ArrayList<LogLineItem>()
            while (true) {
                val next = pendingLogs.poll() ?: break
                batch.add(next)
            }
            if (batch.isNotEmpty()) {
                batch.reverse()
                logs.addAll(0, batch)
                if (logs.size > 350) {
                    logs.removeRange(350, logs.size)
                }
            }
            if (!pendingLogs.isEmpty() && logFlushScheduled.compareAndSet(false, true)) {
                mainHandler.postDelayed(this, 32L)
            }
        }
    }

    private fun addLog(message: String) {
        val ts = formatTimestamp()
        pendingLogs.offer(LogLineItem(id = logSeq.incrementAndGet(), text = "[$ts] $message"))
        if (logFlushScheduled.compareAndSet(false, true)) {
            mainHandler.postDelayed(drainLogsRunnable, 32L)
        }
    }

    private fun refreshUsbDevices() {
        val mgr = usbManager
        val hasHost = hasUsbHostFeature
        bgIoExecutor.execute {
            val list = NativeUsbCore.listAttachedDevices(mgr)
            val summaries = list.map { dev ->
                val proto = NativeUsbCore.detectProtocol(dev)
                val driver = NativeUsbCore.describeDriver(dev)
                val desc = NativeUsbCore.describeDevice(dev)
                AttachedUsbSummary(
                    device = dev,
                    description = desc,
                    protocol = proto,
                    driverLabel = driver.driverLabel
                )
            }
            mainHandler.post {
                if (isDestroyed) return@post
                val ui = strings()
                attachedDevices.clear()
                attachedDevices.addAll(list)
                attachedDeviceSummaries.clear()
                attachedDeviceSummaries.addAll(summaries)
                val hasActive = activeBinding != null || activeDownloadMode != null || activeAdb != null
                if (summaries.isEmpty() && !hasActive) {
                    statusMessage = if (hasHost && mgr != null) ui.usbNoDevice else ui.usbNoHostWarning
                } else if (!hasActive) {
                    val allStorage = summaries.all { it.protocol == DetectedProtocol.USB_MASS_STORAGE }
                    if (allStorage) {
                        isStatusError = false
                        statusMessage = ui.usbMassStorageStatus(summaries.first().description)
                    } else {
                        statusMessage = ui.usbDevicesFound(summaries.size)
                    }
                }
            }
        }
    }

    private fun usbConnectPriority(device: UsbDevice): Int = when (NativeUsbCore.detectProtocol(device)) {
        DetectedProtocol.DOWNLOAD_MODE -> 0
        DetectedProtocol.FASTBOOT -> 1
        DetectedProtocol.ADB -> 2
        DetectedProtocol.SAMSUNG_AT_MODEM -> 3
        DetectedProtocol.EDL_9008 -> 4
        DetectedProtocol.MTK_BROM -> 5
        DetectedProtocol.SONY_FLASHMODE -> 6
        DetectedProtocol.LG_LAF -> 7
        DetectedProtocol.UNISOC_DOWNLOAD -> 8
        DetectedProtocol.UART_SERIAL -> 9
        DetectedProtocol.MTP_ONLY -> 10
        DetectedProtocol.USB_MASS_STORAGE -> 11
        DetectedProtocol.UNKNOWN -> 12
    }

    private fun requestPermissionAndConnect(device: UsbDevice) {
        val mgr = usbManager ?: run {
            isStatusError = true
            statusMessage = strings().usbNoHostWarning
            addLog("USB Host service is unavailable on this device.")
            return
        }
        if (NativeUsbCore.detectProtocol(device) == DetectedProtocol.USB_MASS_STORAGE) {
            val desc = NativeUsbCore.describeDevice(device)
            addLog("فلش مموری USB شناسایی شد ($desc) — برای خواندن فایل‌های فلش بدون قطع شدن درایور usb-storage از مرورگر SAF استفاده کنید.")
            isStatusError = false
            statusMessage = strings().usbMassStorageStatus(desc)
            return
        }
        val alreadyPermitted = runCatching { mgr.hasPermission(device) }.getOrDefault(false)
        if (alreadyPermitted) {
            connectToDevice(device)
        } else {
            addLog("Requesting USB Host permission for ${NativeUsbCore.describeDevice(device)}...")
            runCatching {
                val explicitIntent = Intent(ACTION_USB_PERMISSION).setPackage(packageName)
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pendingIntent = PendingIntent.getBroadcast(this, device.deviceId, explicitIntent, flags)
                mgr.requestPermission(device, pendingIntent)
            }.onFailure { err ->
                val msg = err.message ?: err::class.java.simpleName
                addLog("USB permission request failed: $msg")
                isStatusError = true
                statusMessage = msg
            }
        }
    }

    private fun disconnectActive(asyncClose: Boolean = true) {
        usbConnectEpoch.incrementAndGet()
        isConnectingUsb = false
        connectingDeviceId = -1
        val prevDl = activeDownloadMode
        val prevAdb = activeAdb
        val prevBinding = activeBinding
        if (asyncClose || prevDl?.isWireless == true || prevAdb?.isWireless == true) {
            Thread {
                runCatching { prevDl?.closeTransport() }
                runCatching { prevAdb?.closeTransport() }
                runCatching { prevBinding?.close() }
            }.start()
        } else {
            runCatching { prevDl?.closeTransport() }
            runCatching { prevAdb?.closeTransport() }
            runCatching { prevBinding?.close() }
        }
        activeBinding = null
        activeDownloadMode = null
        activeFastboot = null
        activeAdb = null
        activeAtModem = null
        samAtInfo = null
        fastbootInfo = null
        lowLevelProbeResult = null
        adbModeState = ""
        pitEntries = emptyList()
        progressFraction = 0f
        progressLabel = ""
        isStatusError = false
        statusMessage = strings().usbDisconnectedMsg
    }

    private fun connectWirelessDownloadMode(host: String, portStr: String, enhancedSpeed: Boolean) {
        if (isBusy) return
        val epoch = usbConnectEpoch.incrementAndGet()
        val cleanHost = host.trim().ifBlank { DownloadModeProtocol.DEFAULT_WIRELESS_HOST }
        val parsed = portStr.trim().toIntOrNull()?.takeIf { it in 1..65535 }
        val port = if (parsed == null || parsed == AdbProtocol.DEFAULT_WIRELESS_ADB_PORT) {
            DownloadModeProtocol.DEFAULT_WIRELESS_PORT
        } else {
            parsed
        }
        wirelessPort = port.toString()
        isBusy = true
        isStatusError = false
        progressFraction = 0.25f
        progressLabel = strings().wirelessConnectingMsg
        statusMessage = strings().wirelessConnectingMsg

        val prevDl = activeDownloadMode
        val prevAdb = activeAdb
        val prevBinding = activeBinding
        activeBinding = null
        activeDownloadMode = null
        activeFastboot = null
        activeAdb = null
        activeAtModem = null
        samAtInfo = null
        fastbootInfo = null
        lowLevelProbeResult = null
        adbModeState = ""
        pitEntries = emptyList()

        Thread {
            var dl: DownloadModeProtocol? = null
            var promoted = false
            try {
                runCatching { prevDl?.closeTransport() }
                runCatching { prevAdb?.closeTransport() }
                runCatching { prevBinding?.close() }
                addLog("اتصال بی‌سیم (NetOdin TCP) به $cleanHost:$port...")
                dl = DownloadModeProtocol.connectWireless(cleanHost, port)
                dl.ensureHandshake({ addLog(it) }, enhancedSpeed = enhancedSpeed)
                val dumpedPit = runCatching { dl.dumpPit { addLog(it) } }.getOrElse { emptyList() }
                runCatching { dl.endSessionOnly { addLog(it) } }
                if (usbConnectEpoch.get() != epoch) {
                    dl.closeTransport()
                    return@Thread
                }
                promoted = true
                val endpoint = "$cleanHost:$port"
                runOnUiThread {
                    if (usbConnectEpoch.get() == epoch) {
                        activeDownloadMode = dl
                        pitEntries = dumpedPit
                        isStatusError = false
                        statusMessage = strings().wirelessConnectedMsg(endpoint)
                    } else {
                        Thread { runCatching { dl.closeTransport() } }.start()
                    }
                }
            } catch (t: Throwable) {
                if (!promoted) dl?.closeTransport()
                if (usbConnectEpoch.get() == epoch) {
                    val msg = t.message ?: t::class.java.simpleName
                    addLog("Wireless connection error: $msg")
                    runOnUiThread {
                        if (usbConnectEpoch.get() == epoch) {
                            isStatusError = true
                            statusMessage = msg
                        }
                    }
                }
            } finally {
                runOnUiThread {
                    if (usbConnectEpoch.get() == epoch) {
                        isBusy = false
                        progressFraction = 0f
                        progressLabel = ""
                    }
                }
            }
        }.start()
    }

    private fun connectWirelessAdbMode(host: String, portStr: String) {
        if (isBusy) return
        val epoch = usbConnectEpoch.incrementAndGet()
        val cleanHost = host.trim().ifBlank { DownloadModeProtocol.DEFAULT_WIRELESS_HOST }
        val parsed = portStr.trim().toIntOrNull()?.takeIf { it in 1..65535 }
        val port = if (parsed == null || parsed == DownloadModeProtocol.DEFAULT_WIRELESS_PORT) {
            AdbProtocol.DEFAULT_WIRELESS_ADB_PORT
        } else {
            parsed
        }
        wirelessPort = port.toString()
        isBusy = true
        isStatusError = false
        progressFraction = 0.25f
        progressLabel = "ADB Wi-Fi ($cleanHost:$port)..."
        statusMessage = "در حال اتصال بی‌سیم ADB به $cleanHost:$port..."

        val prevDl = activeDownloadMode
        val prevAdb = activeAdb
        val prevBinding = activeBinding
        activeBinding = null
        activeDownloadMode = null
        activeFastboot = null
        activeAdb = null
        activeAtModem = null
        samAtInfo = null
        fastbootInfo = null
        lowLevelProbeResult = null
        adbModeState = ""
        pitEntries = emptyList()

        Thread {
            var adb: AdbProtocol? = null
            var promoted = false
            try {
                runCatching { prevDl?.closeTransport() }
                runCatching { prevAdb?.closeTransport() }
                runCatching { prevBinding?.close() }
                addLog("اتصال بی‌سیم بدون OTG (ADB Wi-Fi TCP) به $cleanHost:$port...")
                adb = AdbProtocol.connectWireless(cleanHost, port, filesDir)
                val banner = adb.connectAndAuth { addLog(it) }
                if (usbConnectEpoch.get() != epoch) {
                    adb.closeTransport()
                    return@Thread
                }
                promoted = true
                val endpoint = "$cleanHost:$port"
                runOnUiThread {
                    if (usbConnectEpoch.get() == epoch) {
                        activeAdb = adb
                        adbModeState = "${adb.adbMode} (Wi-Fi)"
                        isStatusError = false
                        statusMessage = "ADB بی‌سیم متصل شد ($endpoint) — ${banner.ifBlank { adb.adbMode }}"
                    } else {
                        Thread { runCatching { adb.closeTransport() } }.start()
                    }
                }
            } catch (t: Throwable) {
                if (!promoted) adb?.closeTransport()
                if (usbConnectEpoch.get() == epoch) {
                    val msg = t.message ?: t::class.java.simpleName
                    addLog("Wireless ADB error: $msg")
                    runOnUiThread {
                        if (usbConnectEpoch.get() == epoch) {
                            isStatusError = true
                            statusMessage = msg
                        }
                    }
                }
            } finally {
                runOnUiThread {
                    if (usbConnectEpoch.get() == epoch) {
                        isBusy = false
                        progressFraction = 0f
                        progressLabel = ""
                    }
                }
            }
        }.start()
    }

    private fun connectToDevice(device: UsbDevice, protocolOverride: DetectedProtocol? = null) {
        if (isConnectingUsb && connectingDeviceId == device.deviceId && protocolOverride == null) return
        if (isBusy && !isConnectingUsb && !operationCancelled && activeBinding != null) return

        val epoch = usbConnectEpoch.incrementAndGet()
        isConnectingUsb = true
        connectingDeviceId = device.deviceId
        operationCancelled = false
        cancelRequestedUi = false
        isBusy = true
        isStatusError = false
        progressFraction = 0.15f
        progressLabel = "1/3 · ${strings().usbConnecting}"
        statusMessage = strings().usbConnecting

        val prevDl = activeDownloadMode
        val prevAdb = activeAdb
        val prevBinding = activeBinding
        activeBinding = null
        activeDownloadMode = null
        activeFastboot = null
        activeAdb = null
        activeAtModem = null
        samAtInfo = null
        fastbootInfo = null
        lowLevelProbeResult = null
        adbModeState = ""
        pitEntries = emptyList()

        Thread {
            var pendingBinding: UsbBinding? = null
            var promoted = false
            try {
                // Close any previous binding silently on worker thread without overwriting statusMessage
                runCatching { prevDl?.closeTransport() }
                runCatching { prevAdb?.closeTransport() }
                runCatching { prevBinding?.close() }
                if (usbConnectEpoch.get() != epoch) return@Thread

                val mgr = usbManager ?: throw IllegalStateException("Android USB Host service unavailable.")
                val targetDevice = mgr.deviceList?.values?.firstOrNull { it.deviceId == device.deviceId } ?: device
                val binding = NativeUsbCore.bindDevice(mgr, targetDevice, protocolOverride) { addLog(it) }
                pendingBinding = binding
                if (usbConnectEpoch.get() != epoch) {
                    binding.close()
                    return@Thread
                }

                when (binding.protocol) {
                    DetectedProtocol.DOWNLOAD_MODE -> {
                        val downloader = DownloadModeProtocol(binding)
                        addLog("پورت Download Mode آماده شد (همانند Odin کامپیوتر: Handshake هنگام «شروع فلش» یا «خواندن PIT» انجام می‌شود تا قطع‌ووصل کابل نشست را قفل نکند).")
                        promoted = true
                        runOnUiThread {
                            if (usbConnectEpoch.get() == epoch) {
                                activeBinding = binding
                                activeDownloadMode = downloader
                                pitEntries = emptyList()
                                flashSubTab = 0
                                if (selectedTab == 2) selectedTab = 0
                                statusMessage = "Download Mode آماده (Added!) — ${NativeUsbCore.describeDevice(device)}"
                            } else {
                                Thread { runCatching { binding.close() } }.start()
                            }
                        }
                    }

                    DetectedProtocol.SAMSUNG_AT_MODEM -> {
                        runOnUiThread {
                            if (usbConnectEpoch.get() == epoch) {
                                progressFraction = 0.60f
                                progressLabel = "2/2 · Samsung AT Modem..."
                            }
                        }
                        val modem = SamsungAtModemProtocol(binding)
                        val info = runCatching { modem.probeDeviceInfo { addLog(it) } }.getOrNull()
                        if (usbConnectEpoch.get() != epoch) {
                            binding.close()
                            return@Thread
                        }
                        val specLines = buildList {
                            add("Target USB Link: ${binding.driverProfile.driverLabel} (${NativeUsbCore.describeDevice(device)}) · Protocol=SAMSUNG_AT_MODEM")
                            if (info != null) {
                                add("Target Model: ${info.model.ifBlank { "?" }} · FW=${info.pdaVersion.ifBlank { "?" }} · CSC=${info.cscCode.ifBlank { "?" }} · Group=${info.carrierGroup.ifBlank { "?" }}")
                                if (info.serialNumber.isNotBlank()) add("Target Serial: ${info.serialNumber}")
                                if (info.supportedCscs.isNotEmpty()) add("Target Supported CSCs (${info.supportedCscs.size}): ${info.supportedCscs.take(24).joinToString(", ")}")
                            }
                        }
                        val specTime = formatTimestamp()
                        specLines.forEach { addLog("Target Spec | $it") }
                        promoted = true
                        val summary = listOfNotNull(
                            info?.model?.takeIf { it.isNotBlank() },
                            info?.cscCode?.takeIf { it.isNotBlank() }?.let { "CSC=$it" }
                        ).joinToString(" · ")
                        runOnUiThread {
                            if (usbConnectEpoch.get() == epoch) {
                                activeBinding = binding
                                activeAtModem = modem
                                samAtInfo = info
                                lastTargetSpecLines = specLines
                                lastTargetSpecHeader = "SAMSUNG_AT · ${NativeUsbCore.describeDevice(device)}"
                                lastTargetSpecTimestamp = specTime
                                statusMessage = "Samsung AT Modem — ${summary.ifBlank { NativeUsbCore.describeDevice(device) }}"
                            } else {
                                Thread { runCatching { binding.close() } }.start()
                            }
                        }
                    }

                    DetectedProtocol.ADB -> {
                        runOnUiThread {
                            if (usbConnectEpoch.get() == epoch) {
                                progressFraction = 0.60f
                                progressLabel = "2/2 · ADB Auth..."
                            }
                        }
                        val adb = AdbProtocol(binding, filesDir)
                        val banner = adb.connectAndAuth { addLog(it) }
                        if (usbConnectEpoch.get() != epoch) {
                            binding.close()
                            return@Thread
                        }
                        val devDesc = NativeUsbCore.describeDevice(device)
                        val adbSpecLines = if (!adb.adbMode.equals("sideload", ignoreCase = true)) {
                            runCatching {
                                DeviceSpecsCollector.collectAdbTargetSpecs(
                                    driverSummary = "${binding.driverProfile.driverLabel} ($devDesc)",
                                    adbMode = adb.adbMode,
                                    adbBanner = banner,
                                    execShell = { cmd -> adb.shell(cmd, timeoutMs = 4500) }
                                )
                            }.getOrElse {
                                listOf(
                                    "Target USB Link: ${binding.driverProfile.driverLabel} ($devDesc) · ADB Mode=${adb.adbMode}",
                                    "Target ADB Banner: ${banner.ifBlank { "none" }}"
                                )
                            }
                        } else {
                            listOf(
                                "Target USB Link: ${binding.driverProfile.driverLabel} ($devDesc) · ADB Mode=sideload",
                                "Target ADB Banner: ${banner.ifBlank { "none" }}"
                            )
                        }
                        if (usbConnectEpoch.get() != epoch) {
                            binding.close()
                            return@Thread
                        }
                        val specTime = formatTimestamp()
                        adbSpecLines.forEach { addLog("Target Spec | $it") }
                        val companionModem = if (binding.supportsSamsungAtModem && !adb.adbMode.equals("sideload", ignoreCase = true)) {
                            SamsungAtModemProtocol(binding)
                        } else {
                            null
                        }
                        promoted = true
                        runOnUiThread {
                            if (usbConnectEpoch.get() == epoch) {
                                activeBinding = binding
                                activeAdb = adb
                                activeAtModem = companionModem
                                adbModeState = adb.adbMode
                                lastTargetSpecLines = adbSpecLines
                                lastTargetSpecHeader = "ADB · $devDesc"
                                lastTargetSpecTimestamp = specTime
                                statusMessage = "ADB (${adb.adbMode}) — ${banner.ifBlank { devDesc }}"
                            } else {
                                Thread { runCatching { binding.close() } }.start()
                            }
                        }
                    }

                    DetectedProtocol.FASTBOOT -> {
                        runOnUiThread {
                            if (usbConnectEpoch.get() == epoch) {
                                progressFraction = 0.60f
                                progressLabel = "2/2 · Fastboot..."
                            }
                        }
                        val fb = FastbootProtocol(binding)
                        val info = runCatching { fb.inspectVariables { addLog(it) } }.getOrNull()
                        if (usbConnectEpoch.get() != epoch) {
                            binding.close()
                            return@Thread
                        }
                        val devDesc = NativeUsbCore.describeDevice(device)
                        val fbSpecLines = buildList {
                            add("Target USB Link: ${binding.driverProfile.driverLabel} ($devDesc) · Protocol=FASTBOOT")
                            if (info != null) {
                                addAll(info.toSpecLines())
                            }
                        }
                        val specTime = formatTimestamp()
                        fbSpecLines.forEach { addLog("Target Spec | $it") }
                        val prod = info?.product?.ifBlank { "" } ?: ""
                        addLog("Fastboot ready (product=${prod.ifBlank { "unknown" }}).")
                        promoted = true
                        runOnUiThread {
                            if (usbConnectEpoch.get() == epoch) {
                                activeBinding = binding
                                activeFastboot = fb
                                fastbootInfo = info
                                lastTargetSpecLines = fbSpecLines
                                lastTargetSpecHeader = "FASTBOOT · ${prod.ifBlank { devDesc }}"
                                lastTargetSpecTimestamp = specTime
                                if (selectedTab == 0) flashSubTab = 1
                                statusMessage = "Fastboot — ${prod.ifBlank { devDesc }}"
                            } else {
                                Thread { runCatching { binding.close() } }.start()
                            }
                        }
                    }

                    DetectedProtocol.EDL_9008,
                    DetectedProtocol.MTK_BROM,
                    DetectedProtocol.SONY_FLASHMODE,
                    DetectedProtocol.LG_LAF,
                    DetectedProtocol.UNISOC_DOWNLOAD -> {
                        val probe = UniversalBrandProtocol.probeLowLevelUsbChipset(binding) { addLog(it) }
                        if (usbConnectEpoch.get() != epoch) {
                            binding.close()
                            return@Thread
                        }
                        val devDesc = NativeUsbCore.describeDevice(device)
                        val llSpecLines = buildList {
                            add("Target USB Link: ${binding.driverProfile.driverLabel} ($devDesc) · Protocol=${binding.protocol}")
                            add("Target Chipset Probe: ${probe.headline} · ${probe.chipName}")
                            probe.details.take(6).forEach { add("Target Detail: $it") }
                        }
                        val specTime = formatTimestamp()
                        llSpecLines.forEach { addLog("Target Spec | $it") }
                        promoted = true
                        val targetFlashSub = when (binding.protocol) {
                            DetectedProtocol.EDL_9008, DetectedProtocol.MTK_BROM -> 2
                            else -> 1
                        }
                        runOnUiThread {
                            if (usbConnectEpoch.get() == epoch) {
                                activeBinding = binding
                                lowLevelProbeResult = probe
                                lastTargetSpecLines = llSpecLines
                                lastTargetSpecHeader = "${binding.protocol} · ${probe.chipName.ifBlank { devDesc }}"
                                lastTargetSpecTimestamp = specTime
                                isStatusError = false
                                selectedTab = 0
                                flashSubTab = targetFlashSub
                                statusMessage = "${probe.headline} — ${probe.chipName}"
                            } else {
                                Thread { runCatching { binding.close() } }.start()
                            }
                        }
                    }

                    else -> {
                        binding.close()
                        throw IllegalStateException("No flashable protocol (Download Mode / ADB / Fastboot / Samsung AT) found on device.")
                    }
                }
            } catch (t: Throwable) {
                if (!promoted) {
                    runCatching { pendingBinding?.close() }
                }
                if (usbConnectEpoch.get() == epoch) {
                    val msg = t.message ?: t::class.java.simpleName
                    addLog("Connection error: $msg")
                    runOnUiThread {
                        if (usbConnectEpoch.get() == epoch) {
                            isStatusError = true
                            statusMessage = msg
                        }
                    }
                }
            } finally {
                runOnUiThread {
                    if (usbConnectEpoch.get() == epoch) {
                        isConnectingUsb = false
                        connectingDeviceId = -1
                        isBusy = false
                        progressFraction = 0f
                        progressLabel = ""
                    }
                }
            }
        }.start()
    }

    private fun resolvePickedFile(uri: Uri): PickedFile {
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        var name = "firmware.bin"
        var size = -1L
        contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        if (size <= 0L) {
            size = runCatching {
                contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
            }.getOrDefault(0L)
        }
        if (size <= 0L) {
            size = runCatching {
                contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L
            }.getOrDefault(0L)
        }
        return PickedFile(uri = uri, name = name, size = maxOf(0L, size), enabled = true)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun OtgFlashToolApp(s: UiStrings) {
        val scope = rememberCoroutineScope()

        val slotFiles = remember { mutableStateMapOf<String, PickedFile>() }
        var pickingSlotKey by remember { mutableStateOf("AP") }
        var postFlashRebootMode by remember { mutableStateOf(DownloadModeRebootMode.REBOOT) }
        var verifyMd5 by remember { mutableStateOf(true) }
        var enhancedSpeed by remember { mutableStateOf(true) }
        var autoRepartitionCsc by remember { mutableStateOf(false) }
        var eraseUserdata by remember { mutableStateOf(false) }
        var tflashMode by remember { mutableStateOf(false) }
        var repartitionMode by remember { mutableStateOf(false) }
        var selectedAbSlot by remember { mutableStateOf(DownloadModeAbSlot.AUTO) }
        var customPitFile by remember { mutableStateOf<PickedFile?>(null) }
        var scannedPartitions by remember { mutableStateOf<List<ScannedPartitionItem>>(emptyList()) }
        val excludedPartitionKeys = remember { mutableStateMapOf<String, Boolean>() }
        var showDangerousFlashConfirm by remember { mutableStateOf(false) }
        var pendingMultiTargetFlash by remember { mutableStateOf(false) }

        var fastbootFile by remember { mutableStateOf<PickedFile?>(null) }
        var fastbootPartition by remember { mutableStateOf("boot") }
        var adbCommand by remember { mutableStateOf("getprop ro.product.model") }
        var adbOutput by remember { mutableStateOf("") }
        var sideloadZipFile by remember { mutableStateOf<PickedFile?>(null) }
        var recoveryZipFile by remember { mutableStateOf<PickedFile?>(null) }
        var recoveryRestoreFile by remember { mutableStateOf<PickedFile?>(null) }
        var adbPushFile by remember { mutableStateOf<PickedFile?>(null) }
        var adbPushRemotePath by remember { mutableStateOf("/sdcard/Download/") }
        var pendingApkToZipSource by remember { mutableStateOf<PickedFile?>(null) }
        var samCscInput by remember { mutableStateOf("XSG") }
        val hostPassiveCscReport = remember { SamsungCscEngine.readHostPassiveSummary() }
        var rootCscReport by remember { mutableStateOf<SamsungRootCscReport?>(null) }
        var rootCscCodeInput by remember { mutableStateOf("XSG") }
        var discoveredPatchFiles by remember { mutableStateOf<List<DiscoveredPatchFile>>(emptyList()) }
        var buildPropSource by remember { mutableStateOf(BuildPropSource.GETPROP) }
        var buildPropEntries by remember { mutableStateOf<List<BuildPropEntry>>(emptyList()) }
        var showSafBrowserDialog by remember { mutableStateOf(false) }
        var safBrowserEntries by remember { mutableStateOf<List<SafTreeFileEntry>>(emptyList()) }

        // Root + Flashify Multi-File Queue + Custom Recovery/ROM Finder + Huawei/Honor states
        val queueItems = remember { mutableStateListOf<MultiFlashQueueItem>() }
        var queueTargetMode by remember { mutableStateOf(MultiFlashTargetMode.HOST_ROOTED) }
        var queueBackupBeforeFlash by remember { mutableStateOf(true) }
        var queueWipeCacheAfterZips by remember { mutableStateOf(true) }
        var queuePostReboot by remember { mutableStateOf(PostQueueRebootAction.NONE) }

        var hostSpecProfile by remember {
            mutableStateOf(
                DeviceSpecProfile(
                    source = com.otgflashtool.app.tools.DeviceProfileSource.HOST,
                    brand = Build.MANUFACTURER.orEmpty().trim().ifBlank { Build.BRAND.orEmpty() },
                    model = Build.MODEL.orEmpty().trim(),
                    codename = Build.DEVICE.orEmpty().trim(),
                    socOrBoard = listOf(Build.HARDWARE, Build.BOARD).filter { it.isNotBlank() }.distinct().joinToString(" / "),
                    is64Bit = Build.SUPPORTED_ABIS.any { it.contains("64") },
                    ramGb = 4f,
                    androidSdk = Build.VERSION.SDK_INT,
                    isAb = Build.VERSION.SDK_INT >= 29,
                    trebleSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
                    partitionLayoutHint = "Detecting..."
                )
            )
        }
        var onlineCheckResult by remember { mutableStateOf<OnlineAvailabilityResult?>(null) }
        var isCheckingOnlineAvail by remember { mutableStateOf(false) }
        var libraryArtifacts by remember { mutableStateOf<List<DownloadableArtifact>>(emptyList()) }
        var isFetchingLibrary by remember { mutableStateOf(false) }
        var downloadedLibraryItems by remember { mutableStateOf<List<DownloadedLibraryItem>>(emptyList()) }

        var huaweiFbInfo by remember { mutableStateOf<HuaweiFastbootDeviceInfo?>(null) }
        var huaweiUpdateUri by remember { mutableStateOf<Uri?>(null) }
        var huaweiUpdateFileName by remember { mutableStateOf("") }
        var huaweiUpdateEntries by remember { mutableStateOf<List<HuaweiUpdatePartitionEntry>>(emptyList()) }
        var pendingHuaweiExtractEntry by remember { mutableStateOf<HuaweiUpdatePartitionEntry?>(null) }

        var selectedBrandProfile by remember { mutableStateOf(BrandFlashProfile.ALL_FASTBOOT) }
        var fastbootAllVars by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
        var brandPackageUri by remember { mutableStateOf<Uri?>(null) }
        var brandPackageResult by remember { mutableStateOf<BrandPackageInspectResult?>(null) }
        var brandPackageSteps by remember { mutableStateOf<List<com.otgflashtool.app.protocol.BrandFirmwareStep>>(emptyList()) }

        LaunchedEffect(activeFastboot) {
            if (activeFastboot == null) {
                fastbootAllVars = emptyList()
            }
        }

        // Terminal Emulator + Unified Hybrid Custom Recovery states
        val terminalSessions = remember {
            mutableStateListOf(
                TerminalSessionState(
                    id = "sess_1",
                    title = "Term 1",
                    mode = TerminalTransportMode.HOST_SHELL,
                    cwd = filesDir.absolutePath,
                    lines = listOf(TerminalLine("OTG FlashTool Shell ready.", TerminalLineKind.INFO))
                )
            )
        }
        var activeTerminalSessionId by remember { mutableStateOf("sess_1") }
        var terminalSeqCounter by remember { mutableIntStateOf(1) }

        var hybridScope by remember { mutableStateOf(HybridTargetScope.TARGET_OTG) }
        var hybridSnapshot by remember {
            mutableStateOf(
                HybridCapabilitySnapshot(
                    scope = HybridTargetScope.TARGET_OTG,
                    environmentLabel = "Ready",
                    isStockWithoutCustomRecovery = true,
                    activeSlot = "-",
                    selinuxMode = "-",
                    dynamicPartitions = false,
                    hasPrivilegedShell = false,
                    hasStockAdbOrShizuku = false,
                    hasFastboot = false,
                    availableActionsSummary = "Tap Probe to inspect ADB, FastbootD, Shizuku or Root recovery capabilities."
                )
            )
        }
        var hybridPartitions by remember { mutableStateOf<List<String>>(emptyList()) }
        var hybridMountReport by remember { mutableStateOf("") }
        var hybridMagiskModules by remember { mutableStateOf<List<MagiskModuleEntry>>(emptyList()) }

        // Terminal Persistent Macros + Pro Repair Suite states
        var terminalMacros by remember { mutableStateOf<List<TerminalMacro>>(emptyList()) }
        var proTargetOtg by remember { mutableStateOf(true) }
        var knoxReport by remember { mutableStateOf<KnoxDiagnosticReport?>(null) }
        var payloadUri by remember { mutableStateOf<Uri?>(null) }
        var payloadResult by remember { mutableStateOf<PayloadInspectResult?>(null) }
        var pendingPayloadPartition by remember { mutableStateOf<PayloadPartitionInfo?>(null) }
        var vitalBackupSummary by remember { mutableStateOf<VitalBackupSummary?>(null) }
        var edlStorageReport by remember { mutableStateOf("") }
        var edlRawSteps by remember { mutableStateOf<List<RawProgramStep>>(emptyList()) }
        var mtkScatterParts by remember { mutableStateOf<List<MtkScatterPartition>>(emptyList()) }
        var debloatPackages by remember { mutableStateOf<List<InstalledPackageItem>>(emptyList()) }
        var bootloopDiagnosis by remember { mutableStateOf<BootloopDiagnosisResult?>(null) }
        var shopDiagReport by remember { mutableStateOf("") }

        // Dual-Mode Standalone + App-to-App Peer Link states
        var peerOperationMode by remember { mutableStateOf(AppOperationMode.STANDALONE) }
        var peerListenerActive by remember { mutableStateOf(false) }
        var peerListenerPin by remember { mutableStateOf(PeerLinkEngine.generateDefaultPin()) }
        var peerLocalIpList by remember { mutableStateOf<List<String>>(emptyList()) }
        var peerAllowRemoteControl by remember { mutableStateOf(false) }
        val peerReceivedFiles = remember { mutableStateListOf<PeerReceivedFile>() }
        var peerDiscoveredPeers by remember { mutableStateOf<List<DiscoveredPeer>>(emptyList()) }
        var peerIsScanning by remember { mutableStateOf(false) }
        var peerHostInput by remember { mutableStateOf("") }
        var peerPortInput by remember { mutableStateOf(PeerLinkEngine.DEFAULT_TCP_PORT.toString()) }
        var peerPinInput by remember { mutableStateOf("") }
        var peerConnectedInfo by remember { mutableStateOf<PeerDeviceInfo?>(null) }
        var peerShellOutput by remember { mutableStateOf("") }

        // Multi-App OTG Monitor, Screen Mirror, Live Logcat, .ftf/.pac/AnyKernel3 Parsers & Checksums
        var otgScreenshotBytes by remember { mutableStateOf<ByteArray?>(null) }
        var otgTelemetryText by remember { mutableStateOf("") }
        var otgLogcatText by remember { mutableStateOf("") }
        var otgLogcatPriority by remember { mutableStateOf("I") }
        var otgLogcatFilter by remember { mutableStateOf("") }
        var parsedPackageUri by remember { mutableStateOf<Uri?>(null) }
        var parsedPackageReport by remember { mutableStateOf<ParsedPackageReport?>(null) }
        var fileChecksumReport by remember { mutableStateOf<FileChecksumReport?>(null) }
        var usbDescriptorReport by remember { mutableStateOf("") }

        // Stock Restore, Clean Unroot & Patched AP Clean Install states
        var hostUnrootProbe by remember { mutableStateOf<HostRootRestoreProbe?>(null) }
        var stockBlFile by remember { mutableStateOf<PickedFile?>(null) }
        var stockOfficialApFile by remember { mutableStateOf<PickedFile?>(null) }
        var stockPatchedApFile by remember { mutableStateOf<PickedFile?>(null) }
        var stockCpFile by remember { mutableStateOf<PickedFile?>(null) }
        var stockCscFile by remember { mutableStateOf<PickedFile?>(null) }
        var stockOfficialApInspect by remember { mutableStateOf<StockPackageInspectSummary?>(null) }
        var stockPatchedApInspect by remember { mutableStateOf<StockPackageInspectSummary?>(null) }
        var extractedBootTarResult by remember { mutableStateOf<ExtractedBootTarResult?>(null) }
        var selfRestoreBootFile by remember { mutableStateOf<PickedFile?>(null) }
        var selfRestoreRomZipFile by remember { mutableStateOf<PickedFile?>(null) }
        var selfRestoreMagiskZipFile by remember { mutableStateOf<PickedFile?>(null) }
        var pendingStockPickKey by remember { mutableStateOf("") }

        fun runTerminalCmdInSession(sid: String, rawCmd: String, forcedMode: TerminalTransportMode? = null) {
            val cleanCmd = rawCmd.trim()
            if (cleanCmd.isEmpty()) return
            if (cleanCmd.equals("clear", ignoreCase = true) || cleanCmd.equals("cls", ignoreCase = true)) {
                val idx = terminalSessions.indexOfFirst { it.id == sid }
                if (idx >= 0) {
                    terminalSessions[idx] = terminalSessions[idx].copy(lines = emptyList())
                }
                return
            }
            val startIdx = terminalSessions.indexOfFirst { it.id == sid }
            if (startIdx < 0) return
            val s0 = terminalSessions[startIdx]
            val targetMode = forcedMode ?: s0.mode
            val effectiveCwd = if (forcedMode != null && forcedMode != s0.mode) {
                if (forcedMode == TerminalTransportMode.TARGET_ADB_OTG) "/" else TerminalEmulatorEngine.defaultCwd(this@MainActivity)
            } else {
                s0.cwd
            }
            val updatedHistory = (s0.history + cleanCmd).takeLast(50)
            val promptLine = TerminalLine("$effectiveCwd \$ $cleanCmd", TerminalLineKind.PROMPT)
            terminalSessions[startIdx] = s0.copy(
                mode = targetMode,
                cwd = effectiveCwd,
                isRunning = true,
                history = updatedHistory,
                lines = (s0.lines + promptLine).takeLast(500)
            )
            val rOpt = rootStatusState.optInEnabled
            val rGrant = rootStatusState.isGranted || shizukuStatusState.isRootMode
            val adbSnap = activeAdb
            val isFaNow = currentLanguage.isRtl
            scope.launch {
                val outcome = withContext(Dispatchers.IO) {
                    TerminalEmulatorEngine.executeCommand(
                        context = this@MainActivity,
                        sessionId = sid,
                        mode = targetMode,
                        cwd = effectiveCwd,
                        rawCommand = cleanCmd,
                        rootOptInEnabled = rOpt,
                        rootGranted = rGrant,
                        activeAdb = adbSnap,
                        isFa = isFaNow,
                        onLine = { line ->
                            runOnUiThread {
                                val curIdx = terminalSessions.indexOfFirst { it.id == sid }
                                if (curIdx >= 0) {
                                    val cur = terminalSessions[curIdx]
                                    terminalSessions[curIdx] = cur.copy(
                                        lines = (cur.lines + line).takeLast(500)
                                    )
                                }
                            }
                        }
                    )
                }
                val endIdx = terminalSessions.indexOfFirst { it.id == sid }
                if (endIdx >= 0) {
                    val cur = terminalSessions[endIdx]
                    val tail = if (outcome.exitCode != 0) {
                        cur.lines + TerminalLine("[exit ${outcome.exitCode}]", TerminalLineKind.STDERR)
                    } else cur.lines
                    terminalSessions[endIdx] = cur.copy(
                        cwd = outcome.newCwd,
                        isRunning = false,
                        lines = tail.takeLast(500)
                    )
                }
            }
        }

        fun refreshHybridProbeAsync() {
            val sc = hybridScope
            val rOpt = rootStatusState.optInEnabled
            val rGrant = rootStatusState.isGranted
            val adb = activeAdb
            val fb = activeFastboot
            val fa = currentLanguage.isRtl
            scope.launch {
                val snap = withContext(Dispatchers.IO) {
                    HybridRecoveryEngine.probeCapabilities(
                        context = this@MainActivity,
                        scope = sc,
                        rootOptInEnabled = rOpt,
                        rootGranted = rGrant,
                        activeAdb = adb,
                        activeFastboot = fb,
                        isFa = fa
                    )
                }
                hybridSnapshot = snap
            }
        }

        LaunchedEffect(Unit) {
            val isRtlNow = currentLanguage.isRtl
            val initResult = withContext(Dispatchers.IO) {
                val prof = CustomRomRecoveryEngine.detectHostProfile(this@MainActivity)
                val libItems = FirmwareLibraryEngine.loadDownloadedItems(this@MainActivity)
                val macros = DiagnosticsAndMacrosEngine.loadMacros(this@MainActivity)
                val ips = PeerLinkEngine.getLocalIpv4Addresses()
                val cwd = TerminalEmulatorEngine.defaultCwd(this@MainActivity)
                val banner = TerminalEmulatorEngine.initialBannerLines(this@MainActivity, isRtlNow)
                Triple(prof, libItems, Triple(macros, ips, cwd to banner))
            }
            hostSpecProfile = initResult.first
            downloadedLibraryItems = initResult.second
            terminalMacros = initResult.third.first
            peerLocalIpList = initResult.third.second
            val firstIdx = terminalSessions.indexOfFirst { it.id == "sess_1" }
            if (firstIdx >= 0 && terminalSessions[firstIdx].lines.size <= 1 && !terminalSessions[firstIdx].isRunning) {
                terminalSessions[firstIdx] = terminalSessions[firstIdx].copy(
                    cwd = initResult.third.third.first,
                    lines = initResult.third.third.second
                )
            }
        }

        LaunchedEffect(
            selectedTab,
            rootToolkitSubTab,
            hybridScope,
            activeAdb,
            activeFastboot,
            rootStatusState.isGranted,
            shizukuStatusState.isReady,
            currentLanguage
        ) {
            if (selectedTab == 2 && rootToolkitSubTab == 1) {
                refreshHybridProbeAsync()
            }
        }

        val notifPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) addLog("Foreground notification permission granted.")
        }

        LaunchedEffect(disclaimerAlreadyAccepted) {
            if (disclaimerAlreadyAccepted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val alreadyPrompted = prefs.getBoolean(KEY_NOTIF_PROMPTED, false)
                val perm = ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS)
                if (!alreadyPrompted && perm != PackageManager.PERMISSION_GRANTED) {
                    prefs.edit().putBoolean(KEY_NOTIF_PROMPTED, true).apply()
                    kotlinx.coroutines.delay(350)
                    runCatching { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                }
            }
        }

        LaunchedEffect(autoCheckUpdates) {
            if (autoCheckUpdates) {
                if (updateCheckResult == null && !isCheckingUpdate) {
                    runUpdateCheck(quiet = true)
                }
                if (!isCheckingDriverCores && driverCoreCheckSource == null) {
                    runDriverCoreUpdateCheck(quiet = true)
                }
            }
        }

        val slotPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val slotKey = pickingSlotKey
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    slotFiles[slotKey] = picked
                    scannedPartitions = emptyList()
                    excludedPartitionKeys.clear()
                    addLog("Slot $slotKey selected via SAF: ${picked.name} (${formatBytes(picked.size)})")
                }
            }
        }

        val pitPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    customPitFile = picked
                    repartitionMode = true
                    addLog("Custom PIT file selected: ${picked.name} (${formatBytes(picked.size)})")
                }
            }
        }

        val fastbootPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    fastbootFile = picked
                    addLog("Fastboot image selected: ${picked.name} (${formatBytes(picked.size)})")
                }
            }
        }

        val sideloadZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    sideloadZipFile = picked
                    addLog("ADB Sideload ZIP selected: ${picked.name} (${formatBytes(picked.size)})")
                }
            }
        }

        val recoveryDirectZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    recoveryZipFile = picked
                    addLog("Custom Recovery Direct ZIP selected: ${picked.name} (${formatBytes(picked.size)})")
                }
            }
        }

        val adbPushPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    adbPushFile = picked
                    adbPushRemotePath = "/sdcard/Download/${picked.name}"
                    addLog("ADB Push file selected: ${picked.name} (${formatBytes(picked.size)})")
                }
            }
        }

        val recoveryRestorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    recoveryRestoreFile = picked
                    addLog("Recovery restore image selected: ${picked.name} (${formatBytes(picked.size)})")
                }
            }
        }

        val recoveryBackupCreateLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { destUri ->
            val adb = activeAdb
            if (destUri != null && adb != null) {
                scope.launch {
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0f
                    progressLabel = s.recoveryBackupStartBtn
                    FlashForegroundService.update(
                        this@MainActivity,
                        s.recoveryBackupStartBtn,
                        s.notifFlashKeepConnected,
                        1
                    )
                    var lastPct = -1
                    try {
                        val destName = withContext(Dispatchers.IO) { resolvePickedFile(destUri).name }
                        val savedBytes = withContext(Dispatchers.IO) {
                            adb.backupRecoveryToUri(
                                resolver = contentResolver,
                                destUri = destUri,
                                destName = destName,
                                onLog = { addLog(it) },
                                onProgress = { done, total ->
                                    val frac = if (total > 0L) done.toFloat() / total.toFloat() else 0.2f
                                    val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                    if (pct != lastPct) {
                                        lastPct = pct
                                        FlashForegroundService.update(
                                            this@MainActivity,
                                            "Recovery Backup ($pct%)",
                                            s.notifFlashKeepConnected,
                                            pct
                                        )
                                    }
                                    runOnUiThread {
                                        if (!operationCancelled) {
                                            progressFraction = frac.coerceIn(0.01f, 1f)
                                            progressLabel = "$destName (${formatBytes(done)} / ${formatBytes(total)})"
                                        }
                                    }
                                },
                                isCancelled = { operationCancelled }
                            )
                        }
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = s.recoveryBackupDoneMsg("$destName (${formatBytes(savedBytes)})")
                    } catch (_: CancellationException) {
                        runCatching { contentResolver.delete(destUri, null, null) }
                        addLog(s.operationCancelledMsg)
                        progressFraction = 0f
                        progressLabel = ""
                        isStatusError = false
                        statusMessage = s.operationCancelledMsg
                    } catch (e: Exception) {
                        runCatching { contentResolver.delete(destUri, null, null) }
                        addLog("Recovery backup error: ${e.message}")
                        progressFraction = 0f
                        progressLabel = ""
                        isStatusError = true
                        statusMessage = e.message ?: "Recovery Backup Error"
                    } finally {
                        FlashForegroundService.stop(this@MainActivity)
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val apkInstallPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val adb = activeAdb
            if (uri != null && adb != null) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0f
                    progressLabel = "APK Install (${picked.name})"
                    FlashForegroundService.update(
                        this@MainActivity,
                        "APK Install (${picked.name})",
                        s.notifFlashKeepConnected,
                        1
                    )
                    var lastPct = -1
                    try {
                        val out = withContext(Dispatchers.IO) {
                            adb.installApk(
                                resolver = contentResolver,
                                uri = picked.uri,
                                fileName = picked.name,
                                fileSize = picked.size,
                                onLog = { addLog(it) },
                                onProgress = { sent, total ->
                                    val frac = if (total > 0L) sent.toFloat() / total.toFloat() else 0f
                                    val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                    if (pct != lastPct) {
                                        lastPct = pct
                                        FlashForegroundService.update(
                                            this@MainActivity,
                                            "APK Install ($pct%)",
                                            s.notifFlashKeepConnected,
                                            pct
                                        )
                                    }
                                    runOnUiThread {
                                        if (!operationCancelled) {
                                            progressFraction = frac.coerceIn(0f, 1f)
                                            progressLabel = "${picked.name} (${formatBytes(sent)} / ${formatBytes(total)})"
                                        }
                                    }
                                },
                                isCancelled = { operationCancelled }
                            )
                        }
                        progressFraction = 1f
                        isStatusError = false
                        adbOutput = out.ifBlank { s.adbInstallApkDone(picked.name) }
                        statusMessage = s.adbInstallApkDone(picked.name)
                    } catch (_: CancellationException) {
                        addLog(s.operationCancelledMsg)
                        progressFraction = 0f
                        progressLabel = ""
                        isStatusError = false
                        statusMessage = s.operationCancelledMsg
                    } catch (e: Exception) {
                        addLog("APK install error: ${e.message}")
                        progressFraction = 0f
                        progressLabel = ""
                        isStatusError = true
                        statusMessage = e.message ?: "APK Install Error"
                    } finally {
                        FlashForegroundService.stop(this@MainActivity)
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val createConvertedZipLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/zip")
        ) { destUri ->
            val src = pendingApkToZipSource
            pendingApkToZipSource = null
            if (destUri != null && src != null) {
                scope.launch {
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0.01f
                    progressLabel = s.magiskConvertBtn
                    try {
                        val targetName = withContext(Dispatchers.IO) { resolvePickedFile(destUri).name }
                        withContext(Dispatchers.IO) {
                            contentResolver.openInputStream(src.uri)?.use { input ->
                                contentResolver.openOutputStream(destUri)?.use { output ->
                                    val buffer = ByteArray(65536)
                                    var copied = 0L
                                    val total = maxOf(src.size, 1L)
                                    while (true) {
                                        if (operationCancelled) {
                                            throw CancellationException(s.operationCancelledMsg)
                                        }
                                        val n = input.read(buffer)
                                        if (n <= 0) break
                                        output.write(buffer, 0, n)
                                        copied += n
                                        val frac = (copied.toFloat() / total.toFloat()).coerceIn(0.01f, 1f)
                                        runOnUiThread {
                                            if (!operationCancelled) {
                                                progressFraction = frac
                                                progressLabel = "${src.name} -> $targetName (${formatBytes(copied)})"
                                            }
                                        }
                                    }
                                    output.flush()
                                } ?: throw IllegalStateException("Unable to open destination ZIP file.")
                            } ?: throw IllegalStateException("Unable to read source APK file.")
                        }
                        val savedZip = withContext(Dispatchers.IO) { resolvePickedFile(destUri) }
                        sideloadZipFile = savedZip
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = s.magiskConvertDone(savedZip.name)
                        addLog("Converted Magisk APK -> Flashable ZIP: ${savedZip.name} (${formatBytes(savedZip.size)})")
                    } catch (_: CancellationException) {
                        runCatching { contentResolver.delete(destUri, null, null) }
                        addLog(s.operationCancelledMsg)
                        progressFraction = 0f
                        progressLabel = ""
                        isStatusError = false
                        statusMessage = s.operationCancelledMsg
                    } catch (e: Exception) {
                        runCatching { contentResolver.delete(destUri, null, null) }
                        addLog("APK -> ZIP error: ${e.message}")
                        progressFraction = 0f
                        progressLabel = ""
                        isStatusError = true
                        statusMessage = e.message ?: "APK Conversion Error"
                    } finally {
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val apkToZipSourcePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    val validPkHeader = withContext(Dispatchers.IO) {
                        runCatching {
                            contentResolver.openInputStream(uri)?.use { input ->
                                val header = ByteArray(2)
                                val read = input.read(header)
                                read == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
                            } ?: false
                        }.getOrDefault(false)
                    }
                    if (!validPkHeader) {
                        addLog("Invalid APK/ZIP header for ${picked.name}")
                        isStatusError = true
                        statusMessage = s.magiskInvalidApkError
                    } else {
                        pendingApkToZipSource = picked
                        val baseName = picked.name.substringBeforeLast('.', picked.name)
                        val suggestedZipName = if (picked.name.endsWith(".zip", ignoreCase = true)) {
                            picked.name
                        } else {
                            "$baseName.zip"
                        }
                        addLog("Valid Magisk APK (${picked.name}) selected — choose save location for $suggestedZipName")
                        createConvertedZipLauncher.launch(suggestedZipName)
                    }
                }
            }
        }

        val safFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
            if (treeUri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                scope.launch {
                    isBusy = true
                    progressFraction = 0.25f
                    progressLabel = s.usbBrowseFlashBtn
                    try {
                        val entries = withContext(Dispatchers.IO) {
                            SafTreeBrowser.listFirmwareFiles(contentResolver, treeUri)
                        }
                        safBrowserEntries = entries
                        showSafBrowserDialog = true
                        addLog("SAF Browser: ${entries.size} فایل قابل فلش در مسیر/فلش USB پیدا شد.")
                    } catch (e: Exception) {
                        addLog("SAF folder read error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "SAF Folder Error"
                    } finally {
                        progressFraction = 0f
                        progressLabel = ""
                        isBusy = false
                    }
                }
            }
        }

        val patchFinderTreePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
            if (treeUri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                scope.launch {
                    isBusy = true
                    progressFraction = 0.3f
                    progressLabel = if (currentLanguage.isRtl) "در حال اسکن و دسته‌بندی فایل‌های پچ..." else "Scanning & categorizing patch files..."
                    try {
                        val found = withContext(Dispatchers.IO) {
                            PatchFinderEngine.scanSafTreeForPatches(contentResolver, treeUri)
                        }
                        discoveredPatchFiles = found
                        isStatusError = false
                        statusMessage = if (currentLanguage.isRtl) {
                            "${found.size} فایل پچ/بکاپ پیدا و دسته‌بندی شد ✅"
                        } else {
                            "${found.size} patch/backup files indexed & categorized ✅"
                        }
                        addLog("Patch Finder (SAF): ${found.size} files found.")
                    } catch (e: Exception) {
                        isStatusError = true
                        statusMessage = e.message ?: "Patch Finder Error"
                        addLog("Patch Finder Error: ${e.message}")
                    } finally {
                        progressFraction = 0f
                        progressLabel = ""
                        isBusy = false
                    }
                }
            }
        }

        val buildPropExportLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("text/plain")
        ) { uri ->
            if (uri != null) {
                val snapshot = buildPropEntries
                val srcLabel = buildPropSource.path
                scope.launch {
                    isBusy = true
                    try {
                        val count = withContext(Dispatchers.IO) {
                            BuildPropEngine.exportPropsToUri(this@MainActivity, uri, snapshot, srcLabel)
                        }
                        isStatusError = false
                        statusMessage = if (currentLanguage.isRtl) {
                            "$count پراپرتی در فایل ذخیره شد ✅"
                        } else {
                            "Exported $count properties ✅"
                        }
                        addLog("build.prop exported ($count entries from $srcLabel).")
                    } catch (e: Exception) {
                        isStatusError = true
                        statusMessage = e.message ?: "Export Error"
                    } finally {
                        isBusy = false
                    }
                }
            }
        }

        val queueMultiPickerReplace = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->
            if (uris.isNotEmpty()) {
                scope.launch {
                    val pickedList = withContext(Dispatchers.IO) {
                        uris.map { resolvePickedFile(it) }
                    }
                    queueItems.clear()
                    pickedList.forEachIndexed { idx, picked ->
                        queueItems.add(
                            MultiFlashQueueItem(
                                id = "${System.currentTimeMillis()}_${idx}_${picked.name}",
                                uri = picked.uri,
                                name = picked.name,
                                size = picked.size,
                                type = RootEngine.classifyQueueFile(picked.name),
                                enabled = true
                            )
                        )
                    }
                    addLog("صف چندگانه Flashify: ${pickedList.size} فایل هم‌زمان انتخاب شد ✅")
                }
            }
        }

        val queueMultiPickerAppend = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->
            if (uris.isNotEmpty()) {
                scope.launch {
                    val pickedList = withContext(Dispatchers.IO) {
                        uris.map { resolvePickedFile(it) }
                    }
                    pickedList.forEachIndexed { idx, picked ->
                        queueItems.add(
                            MultiFlashQueueItem(
                                id = "${System.currentTimeMillis()}_add_${idx}_${picked.name}",
                                uri = picked.uri,
                                name = picked.name,
                                size = picked.size,
                                type = RootEngine.classifyQueueFile(picked.name),
                                enabled = true
                            )
                        )
                    }
                    addLog("${pickedList.size} فایل به انتهای صف اضافه شد ✅")
                }
            }
        }

        val huaweiUpdatePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isBusy = true
                    progressFraction = 0.25f
                    progressLabel = "اسکن پکیج هواوی..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        huaweiUpdateUri = picked.uri
                        huaweiUpdateFileName = picked.name
                        progressLabel = "اسکن ${picked.name}..."
                        val entries = withContext(Dispatchers.IO) {
                            HuaweiHonorProtocol.inspectUpdateApp(contentResolver, picked.uri) { addLog(it) }
                        }
                        huaweiUpdateEntries = entries
                        isStatusError = false
                        statusMessage = "${picked.name}: ${entries.size} پارتیشن یافت شد ✅"
                    } catch (e: Exception) {
                        addLog("Huawei UPDATE.APP error: ${e.message}")
                        huaweiUpdateEntries = emptyList()
                        isStatusError = true
                        statusMessage = e.message ?: "UPDATE.APP Parse Error"
                    } finally {
                        progressFraction = 0f
                        progressLabel = ""
                        isBusy = false
                    }
                }
            }
        }

        val brandPackagePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isBusy = true
                    progressFraction = 0.2f
                    progressLabel = "اسکن پکیج برند..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        brandPackageUri = picked.uri
                        progressLabel = "اسکن پکیج ${picked.name}..."
                        val res = withContext(Dispatchers.IO) {
                            UniversalBrandProtocol.inspectFirmwarePackage(
                                resolver = contentResolver,
                                uri = picked.uri,
                                fileName = picked.name,
                                onLog = { addLog(it) }
                            )
                        }
                        brandPackageResult = res
                        brandPackageSteps = res.steps
                        isStatusError = false
                        statusMessage = "${picked.name}: ${res.steps.size} مرحله استخراج شد ✅"
                    } catch (e: Exception) {
                        addLog("Brand Package inspect error: ${e.message}")
                        brandPackageResult = null
                        brandPackageSteps = emptyList()
                        isStatusError = true
                        statusMessage = e.message ?: "Package Inspect Error"
                    } finally {
                        progressFraction = 0f
                        progressLabel = ""
                        isBusy = false
                    }
                }
            }
        }

        val hybridApkPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                val sc = hybridScope
                val adb = activeAdb
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0.05f
                    progressLabel = "نصب APK: ${picked.name}..."
                    try {
                        val res = withContext(Dispatchers.IO) {
                            if (sc == HybridTargetScope.TARGET_OTG) {
                                val targetAdb = adb ?: throw IllegalStateException("گوشی دوم در حالت ADB متصل نیست.")
                                targetAdb.installApk(
                                    resolver = contentResolver,
                                    uri = picked.uri,
                                    fileName = picked.name,
                                    fileSize = picked.size,
                                    onLog = { addLog(it) },
                                    onProgress = { sent, total ->
                                        val frac = (sent.toFloat() / maxOf(total, 1L)).coerceIn(0.05f, 0.9f)
                                        runOnUiThread { progressFraction = frac }
                                    },
                                    isCancelled = { operationCancelled }
                                )
                            } else {
                                val tempDir = externalCacheDir ?: cacheDir
                                val safeName = picked.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "hybrid.apk" }
                                val tempFile = java.io.File(tempDir, safeName)
                                try {
                                    contentResolver.openInputStream(picked.uri)?.use { input ->
                                        tempFile.outputStream().use { out -> input.copyTo(out) }
                                    } ?: throw IllegalStateException("خطا در خواندن فایل APK")
                                    val cmd = "pm install -r '${tempFile.absolutePath}' 2>&1"
                                    val execRes = RootEngine.execPrivileged(
                                        context = this@MainActivity,
                                        useShizukuRoot = !rootStatusState.isGranted,
                                        script = cmd,
                                        timeoutSec = 90L
                                    )
                                    execRes.combined.ifBlank { if (execRes.isSuccess) "Success" else "Failed" }
                                } finally {
                                    runCatching { tempFile.delete() }
                                }
                            }
                        }
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = "نصب APK تکمیل شد: $res ✅"
                    } catch (e: Exception) {
                        addLog("Hybrid APK Install Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "APK Install Error"
                    } finally {
                        progressFraction = 0f
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val hybridVbmetaPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                val fb = activeFastboot
                if (fb == null) {
                    isStatusError = true
                    statusMessage = "برای پچ و فلش vbmeta گوشی را در حالت Fastboot وصل کنید."
                    return@rememberLauncherForActivityResult
                }
                val slot = fastbootInfo?.currentSlot?.trim().orEmpty()
                val targetPart = if (slot == "_a" || slot == "_b") "vbmeta$slot" else "vbmeta"
                scope.launch {
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0.1f
                    progressLabel = "پچ و فلش $targetPart..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        withContext(Dispatchers.IO) {
                            val patched = HybridRecoveryEngine.patchVbmetaFlagsDisableVerity(
                                resolver = contentResolver,
                                sourceUri = picked.uri,
                                cacheDir = cacheDir,
                                onLog = { addLog(it) }
                            )
                            try {
                                fb.flashUri(
                                    resolver = contentResolver,
                                    partition = targetPart,
                                    uri = Uri.fromFile(patched),
                                    fileName = patched.name,
                                    fileSize = patched.length(),
                                    onLog = { addLog(it) },
                                    onProgress = { sent, total ->
                                        val frac = (0.2f + 0.8f * (sent.toFloat() / maxOf(total, 1L))).coerceIn(0.2f, 1f)
                                        runOnUiThread { progressFraction = frac }
                                    },
                                    isCancelled = { operationCancelled }
                                )
                            } finally {
                                runCatching { patched.delete() }
                            }
                        }
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = "پارتیشن $targetPart با dm-verity غیرفعال فلش شد ✅"
                    } catch (_: CancellationException) {
                        addLog(s.operationCancelledMsg)
                        isStatusError = false
                        statusMessage = s.operationCancelledMsg
                    } catch (e: Exception) {
                        addLog("Hybrid vbmeta Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "vbmeta Patch/Flash Error"
                    } finally {
                        progressFraction = 0f
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val payloadSourcePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isBusy = true
                    progressFraction = 0.25f
                    progressLabel = "خواندن مانیفست payload.bin..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        progressLabel = "خواندن مانیفست ${picked.name}..."
                        val parsed = withContext(Dispatchers.IO) {
                            PayloadDumperEngine.inspectPayload(
                                resolver = contentResolver,
                                uri = picked.uri,
                                fileName = picked.name,
                                onLog = { addLog(it) }
                            )
                        }
                        payloadUri = picked.uri
                        payloadResult = parsed
                        isStatusError = false
                        statusMessage = "مانیفست payload.bin با ${parsed.partitions.size} پارتیشن آماده است ✅"
                    } catch (e: Exception) {
                        addLog("Payload Inspect Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "Payload Inspect Error"
                    } finally {
                        progressFraction = 0f
                        isBusy = false
                    }
                }
            }
        }

        val payloadExtractSaveLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { destUri ->
            val srcUri = payloadUri
            val inspect = payloadResult
            val part = pendingPayloadPartition
            pendingPayloadPartition = null
            if (destUri != null && srcUri != null && inspect != null && part != null) {
                scope.launch {
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0.05f
                    progressLabel = "استخراج ${part.name}.img..."
                    try {
                        val (written, sha) = withContext(Dispatchers.IO) {
                            PayloadDumperEngine.extractPartitionToUri(
                                resolver = contentResolver,
                                payloadUri = srcUri,
                                inspect = inspect,
                                partition = part,
                                destUri = destUri,
                                cacheDir = cacheDir,
                                onLog = { addLog(it) },
                                onProgress = { doneOps, totalOps ->
                                    val frac = (doneOps.toFloat() / maxOf(totalOps, 1)).coerceIn(0.05f, 0.99f)
                                    runOnUiThread { progressFraction = frac }
                                },
                                isCancelled = { operationCancelled }
                            )
                        }
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = "${part.name}.img استخراج و تایید شد (${formatBytes(written)} · SHA256=${sha.take(12)}…) ✅"
                    } catch (_: CancellationException) {
                        runCatching { contentResolver.delete(destUri, null, null) }
                        addLog(s.operationCancelledMsg)
                        isStatusError = false
                        statusMessage = s.operationCancelledMsg
                    } catch (e: Exception) {
                        runCatching { contentResolver.delete(destUri, null, null) }
                        addLog("Payload Extract Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "Payload Extract Error"
                    } finally {
                        progressFraction = 0f
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val edlFirehosePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                val binding = activeBinding
                if (binding == null || binding.protocol != DetectedProtocol.EDL_9008) {
                    isStatusError = true
                    statusMessage = "ابتدا گوشی را در حالت Qualcomm EDL 9008 (05C6:9008) متصل کنید."
                    return@rememberLauncherForActivityResult
                }
                scope.launch {
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0.05f
                    progressLabel = "Sahara Firehose..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        progressLabel = "Sahara Firehose: ${picked.name}..."
                        val msg = withContext(Dispatchers.IO) {
                            ChipsetUnbrickEngine.uploadFirehoseProgrammer(
                                binding = binding,
                                resolver = contentResolver,
                                progUri = picked.uri,
                                progName = picked.name,
                                cacheDir = cacheDir,
                                onLog = { addLog(it) },
                                onProgress = { sent, total ->
                                    val frac = (sent.toFloat() / maxOf(total, 1L)).coerceIn(0.05f, 0.99f)
                                    runOnUiThread { progressFraction = frac }
                                },
                                isCancelled = { operationCancelled }
                            )
                        }
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = msg
                    } catch (_: CancellationException) {
                        addLog(s.operationCancelledMsg)
                        isStatusError = false
                        statusMessage = s.operationCancelledMsg
                    } catch (e: Exception) {
                        addLog("EDL Sahara Firehose Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "EDL Firehose Error"
                    } finally {
                        progressFraction = 0f
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val edlRawProgramPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isBusy = true
                    try {
                        val steps = withContext(Dispatchers.IO) {
                            ChipsetUnbrickEngine.parseRawProgramXml(contentResolver, uri)
                        }
                        edlRawSteps = steps
                        isStatusError = false
                        statusMessage = "${steps.size} مرحله پارتیشن از rawprogram.xml خوانده شد ✅"
                    } catch (e: Exception) {
                        isStatusError = true
                        statusMessage = e.message ?: "rawprogram.xml Error"
                    } finally {
                        isBusy = false
                    }
                }
            }
        }

        val mtkScatterPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isBusy = true
                    try {
                        val parts = withContext(Dispatchers.IO) {
                            ChipsetUnbrickEngine.parseMtkScatter(contentResolver, uri)
                        }
                        mtkScatterParts = parts
                        isStatusError = false
                        statusMessage = "${parts.size} پارتیشن از Scatter خوانده شد ✅"
                    } catch (e: Exception) {
                        isStatusError = true
                        statusMessage = e.message ?: "MTK Scatter Parse Error"
                    } finally {
                        isBusy = false
                    }
                }
            }
        }

        val splitApkBundlePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                val targetOtg = proTargetOtg
                val rGrant = rootStatusState.isGranted
                val adbSnap = activeAdb
                scope.launch {
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0.08f
                    progressLabel = "نصب بسته APK/XAPK..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        progressLabel = "نصب بسته ${picked.name}..."
                        val msg = withContext(Dispatchers.IO) {
                            AppManagerAndKnoxEngine.installSplitOrSinglePackage(
                                context = this@MainActivity,
                                resolver = contentResolver,
                                uri = picked.uri,
                                fileName = picked.name,
                                fileSize = picked.size,
                                onTargetOtg = targetOtg,
                                rootGranted = rGrant,
                                activeAdb = adbSnap,
                                cacheDir = cacheDir,
                                onLog = { addLog(it) },
                                onProgress = { done, total ->
                                    val frac = (done.toFloat() / maxOf(total, 1)).coerceIn(0.08f, 0.99f)
                                    runOnUiThread { progressFraction = frac }
                                },
                                isCancelled = { operationCancelled }
                            )
                        }
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = msg
                    } catch (_: CancellationException) {
                        addLog(s.operationCancelledMsg)
                        isStatusError = false
                        statusMessage = s.operationCancelledMsg
                    } catch (e: Exception) {
                        addLog("Split APK Install Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "Split APK Error"
                    } finally {
                        progressFraction = 0f
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val peerFileBeamPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            val connectedPeer = peerConnectedInfo
            if (uri != null && connectedPeer != null) {
                val targetHost = peerHostInput.trim().ifBlank { connectedPeer.hostIp }
                val targetPort = peerPortInput.trim().toIntOrNull() ?: PeerLinkEngine.DEFAULT_TCP_PORT
                val targetPin = peerPinInput.trim()
                val targetCodename = connectedPeer.codename
                scope.launch {
                    isBusy = true
                    progressFraction = 0.02f
                    progressLabel = "آماده‌سازی ارسال فایل..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        progressLabel = "ارسال ${picked.name} به گوشی مقابل..."
                        var lastPct = -1
                        val msg = withContext(Dispatchers.IO) {
                            PeerLinkEngine.pushFileToPeer(
                                context = this@MainActivity,
                                host = targetHost,
                                port = targetPort,
                                pin = targetPin,
                                uri = picked.uri,
                                fileName = picked.name,
                                fileSize = picked.size,
                                codename = targetCodename,
                                autoAddQueue = true,
                                onProgress = { sent, tot ->
                                    val frac = if (tot > 0L) (sent.toFloat() / tot.toFloat()).coerceIn(0.01f, 1f) else 0.3f
                                    val pct = (frac * 100f).toInt()
                                    if (pct != lastPct) {
                                        lastPct = pct
                                        runOnUiThread {
                                            progressFraction = frac
                                            progressLabel = "Peer Beam (${picked.name}): $pct%"
                                        }
                                    }
                                }
                            )
                        }
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = msg
                        addLog("Peer Beam ✅: $msg")
                    } catch (e: Exception) {
                        addLog("Peer Beam Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "Peer Beam Error"
                    } finally {
                        progressFraction = 0f
                        isBusy = false
                    }
                }
            }
        }

        val huaweiExtractCreateLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { destUri ->
            val srcUri = huaweiUpdateUri
            val entry = pendingHuaweiExtractEntry
            pendingHuaweiExtractEntry = null
            if (destUri != null && srcUri != null && entry != null) {
                scope.launch {
                    resetOperationCancellation()
                    isBusy = true
                    progressFraction = 0.05f
                    progressLabel = "استخراج ${entry.name}..."
                    try {
                        val written = withContext(Dispatchers.IO) {
                            HuaweiHonorProtocol.extractEntryToUri(
                                resolver = contentResolver,
                                sourceUri = srcUri,
                                entry = entry,
                                destUri = destUri,
                                onProgress = { done, total ->
                                    val frac = if (total > 0L) done.toFloat() / total.toFloat() else 0.5f
                                    runOnUiThread { progressFraction = frac.coerceIn(0.02f, 1f) }
                                },
                                isCancelled = { operationCancelled }
                            )
                        }
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = "پارتیشن ${entry.name} (${formatBytes(written)}) استخراج شد ✅"
                        addLog(statusMessage)
                    } catch (_: CancellationException) {
                        runCatching { contentResolver.delete(destUri, null, null) }
                        addLog(s.operationCancelledMsg)
                        isStatusError = false
                        statusMessage = s.operationCancelledMsg
                    } catch (e: Exception) {
                        runCatching { contentResolver.delete(destUri, null, null) }
                        addLog("استخراج پارتیشن هواوی ناموفق بود: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "Extract Error"
                    } finally {
                        progressFraction = 0f
                        resetOperationCancellation()
                        isBusy = false
                    }
                }
            }
        }

        val otgPackageInspectPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                parsedPackageUri = uri
                scope.launch {
                    isBusy = true
                    progressFraction = 0.25f
                    progressLabel = "تحلیل پکیج..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        progressLabel = "تحلیل ${picked.name}..."
                        val rep = withContext(Dispatchers.IO) {
                            MultiAppToolboxEngine.inspectAnyFirmwareOrKernelPackage(
                                resolver = contentResolver,
                                uri = uri,
                                fileName = picked.name
                            )
                        }
                        parsedPackageReport = rep
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = "${rep.title}: ${rep.summary} ✅"
                        addLog("Package Parser ✅: ${rep.title} (${rep.summary})")
                    } catch (e: Exception) {
                        addLog("Package Parser Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "Parse Error"
                    } finally {
                        progressFraction = 0f
                        isBusy = false
                    }
                }
            }
        }

        val checksumFilePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isBusy = true
                    progressFraction = 0.35f
                    progressLabel = "محاسبه MD5 / SHA / CRC32..."
                    try {
                        val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                        val chk = withContext(Dispatchers.IO) {
                            MultiAppToolboxEngine.computeFileChecksums(
                                resolver = contentResolver,
                                uri = uri,
                                fileName = picked.name
                            )
                        }
                        fileChecksumReport = chk
                        progressFraction = 1f
                        isStatusError = false
                        statusMessage = "هش فایل ${chk.fileName} محاسبه شد ✅"
                        addLog("Checksum ✅: ${chk.fileName} · SHA256=${chk.sha256}")
                    } catch (e: Exception) {
                        addLog("Checksum Error: ${e.message}")
                        isStatusError = true
                        statusMessage = e.message ?: "Checksum Error"
                    } finally {
                        progressFraction = 0f
                        isBusy = false
                    }
                }
            }
        }

        val stockRestoreFilePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            val key = pendingStockPickKey
            pendingStockPickKey = ""
            if (uri != null && key.isNotBlank()) {
                scope.launch {
                    val picked = withContext(Dispatchers.IO) { resolvePickedFile(uri) }
                    when (key) {
                        "BL" -> stockBlFile = picked
                        "CP" -> stockCpFile = picked
                        "CSC" -> stockCscFile = picked
                        "SELF_BOOT" -> selfRestoreBootFile = picked
                        "SELF_ROM_ZIP" -> selfRestoreRomZipFile = picked
                        "SELF_MAGISK_ZIP" -> selfRestoreMagiskZipFile = picked
                        "AP_OFFICIAL" -> {
                            stockOfficialApFile = picked
                            extractedBootTarResult = null
                            val summary = withContext(Dispatchers.IO) {
                                StockRestoreAndPatchEngine.inspectTargetStockPackage(
                                    resolver = contentResolver,
                                    uri = picked.uri,
                                    fileName = picked.name,
                                    fileSize = picked.size
                                )
                            }
                            stockOfficialApInspect = summary
                            addLog("AP Official Inspect: ${summary.summaryFa}")
                        }
                        "AP_PATCHED" -> {
                            stockPatchedApFile = picked
                            val summary = withContext(Dispatchers.IO) {
                                StockRestoreAndPatchEngine.inspectTargetStockPackage(
                                    resolver = contentResolver,
                                    uri = picked.uri,
                                    fileName = picked.name,
                                    fileSize = picked.size
                                )
                            }
                            stockPatchedApInspect = summary
                            addLog("Patched AP Inspect: ${summary.summaryFa}")
                        }
                    }
                }
            }
        }

        if (showSafBrowserDialog) {
            SafFlashBrowserDialog(
                s = s,
                entries = safBrowserEntries,
                onPickAnotherFolder = {
                    showSafBrowserDialog = false
                    safFolderPicker.launch(null)
                },
                onAutoLoadSamsungSlots = {
                    val order = listOf("BL", "AP", "CP", "CSC", "UMS", "PIT")
                    var count = 0
                    for (slotKey in order) {
                        val matches = safBrowserEntries.filter { it.detectedSlot == slotKey }
                        val chosen = if (slotKey == "CSC") {
                            matches.firstOrNull { it.isHomeCsc } ?: matches.firstOrNull()
                        } else {
                            matches.firstOrNull()
                        }
                        if (chosen != null) {
                            val picked = PickedFile(chosen.uri, chosen.name, chosen.size, enabled = true)
                            if (slotKey == "PIT") {
                                customPitFile = picked
                                repartitionMode = true
                            } else {
                                slotFiles[slotKey] = picked
                            }
                            count++
                        }
                    }
                    scannedPartitions = emptyList()
                    excludedPartitionKeys.clear()
                    showSafBrowserDialog = false
                    isStatusError = false
                    statusMessage = s.safBrowserAutoFillDone(count)
                    addLog("SAF Auto-Fill: $count فایل رام سامسونگ از فلش/پوشه بارگذاری شد ✅")
                },
                onAssignEntry = { entry, targetSlot ->
                    val picked = PickedFile(entry.uri, entry.name, entry.size, enabled = true)
                    when (targetSlot) {
                        "BL", "AP", "CP", "CSC", "UMS" -> {
                            slotFiles[targetSlot] = picked
                            scannedPartitions = emptyList()
                            excludedPartitionKeys.clear()
                        }
                        "PIT" -> {
                            customPitFile = picked
                            repartitionMode = true
                        }
                        "TWRP" -> recoveryZipFile = picked
                        "SIDELOAD" -> sideloadZipFile = picked
                        "FASTBOOT" -> {
                            fastbootFile = picked
                            if (entry.name.contains("recovery", ignoreCase = true) || entry.name.contains("twrp", ignoreCase = true)) {
                                recoveryRestoreFile = picked
                                fastbootPartition = "recovery"
                            } else if (entry.name.contains("init_boot", ignoreCase = true)) {
                                fastbootPartition = "init_boot"
                            } else if (entry.name.contains("boot", ignoreCase = true)) {
                                fastbootPartition = "boot"
                            }
                        }
                    }
                    isStatusError = false
                    statusMessage = s.safBrowserLoadSlotDone(entry.name, targetSlot)
                    addLog("SAF Load [$targetSlot]: ${entry.name} (${formatBytes(entry.size)})")
                },
                onDismiss = { showSafBrowserDialog = false }
            )
        }

        // Step 1 on first launch (or from TopAppBar): 14-Language Picker Dialog
        if (showLanguagePickerDialog) {
            LanguagePickerDialog(
                s = s,
                selectedLanguage = currentLanguage,
                mandatory = !langAlreadyChosen,
                onSelectLanguage = { chosen ->
                    setAppLanguage(chosen, markInitialChosen = true)
                    showLanguagePickerDialog = false
                    if (!disclaimerAlreadyAccepted) {
                        showDisclaimerDialog = true
                    }
                },
                onDismiss = {
                    if (langAlreadyChosen) {
                        showLanguagePickerDialog = false
                    }
                }
            )
        }

        // Step 2 on first launch (or from Settings): Safety Disclaimer Dialog
        if (!showLanguagePickerDialog && showDisclaimerDialog) {
            SafetyDisclaimerDialog(
                s = s,
                mandatory = !disclaimerAlreadyAccepted,
                onAccept = {
                    getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_DISCLAIMER_ACCEPTED, true)
                        .apply()
                    disclaimerAlreadyAccepted = true
                    showDisclaimerDialog = false
                },
                onCloseOnly = {
                    if (disclaimerAlreadyAccepted) showDisclaimerDialog = false
                }
            )
        }

        if (showCrashDialog && !lastCrashTraceState.isNullOrBlank()) {
            CrashRecoveryDialog(
                s = s,
                crashTrace = lastCrashTraceState.orEmpty(),
                onCopyTrace = {
                    copyTextToClipboard("OTG FlashTool Crash Trace", lastCrashTraceState.orEmpty(), s.crashCopiedMsg)
                },
                onOpenBugReport = {
                    showCrashDialog = false
                    showBugReportDialog = true
                },
                onDismiss = {
                    showCrashDialog = false
                    getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .remove(KEY_LAST_CRASH_TRACE)
                        .apply()
                }
            )
        }

        if (showBugReportDialog) {
            val bugReportSpecsPreview = remember(
                showBugReportDialog,
                attachedDeviceSummaries.size,
                activeBinding,
                activeAdb,
                fastbootInfo,
                samAtInfo,
                lowLevelProbeResult
            ) {
                buildAutoSpecsPreview()
            }
            BugReportDialog(
                s = s,
                autoSpecsPreview = bugReportSpecsPreview,
                userNote = bugReportNote,
                onUserNoteChange = { bugReportNote = it },
                onSendEmail = {
                    val report = buildDiagnosticReport(bugReportNote)
                    showBugReportDialog = false
                    sendBugReportEmail(report)
                },
                onCopyReport = {
                    val report = buildDiagnosticReport(bugReportNote)
                    copyTextToClipboard("OTG FlashTool Bug Report", report, s.bugReportCopiedMsg)
                    showBugReportDialog = false
                },
                onOpenGithubIssue = {
                    val report = buildDiagnosticReport(bugReportNote)
                    copyTextToClipboard("OTG FlashTool Bug Report", report, s.bugReportCopiedMsg)
                    showBugReportDialog = false
                    openExternalUrl(GITHUB_ISSUES_URL)
                },
                onDismiss = { showBugReportDialog = false }
            )
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = s.appTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "($APP_VERSION_LABEL)",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF93C5FD),
                                        maxLines = 1
                                    )
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = s.appSubtitle,
                                    fontSize = 10.sp,
                                    color = Color(0xFF94A3B8),
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        OutlinedButton(
                            onClick = { showLanguagePickerDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = currentLanguage.code.uppercase(Locale.US),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF0F172A),
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0F172A)) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Usb, contentDescription = null) },
                        label = { Text(s.navFlash, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Build, contentDescription = null) },
                        label = { Text(s.navAdb, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Security, contentDescription = null) },
                        label = { Text(s.navRoot, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.HelpOutline, contentDescription = null) },
                        label = { Text(s.navGuide, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                        label = { Text(s.navLogs, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 5,
                        onClick = { selectedTab = 5 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text(s.navAbout, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                OperationProgressBanner(
                    s = s,
                    isBusy = isBusy,
                    progressFraction = progressFraction,
                    progressLabel = progressLabel,
                    cancelRequestedUi = cancelRequestedUi,
                    onCancel = { requestOperationCancellation() }
                )

                fun collectSelectedSlotInputs(): List<DownloadModeSlotInput> =
                    FIRMWARE_SLOTS.mapNotNull { meta ->
                        val f = slotFiles[meta.key]
                        if (f != null && f.enabled) {
                            DownloadModeSlotInput(meta.key, f.uri, f.name, f.size)
                        } else {
                            null
                        }
                    }

                fun buildCurrentFlashOptions(): DownloadModeFlashOptions =
                    DownloadModeFlashOptions(
                        rebootMode = postFlashRebootMode,
                        verifyMd5 = verifyMd5,
                        enhancedSpeed = enhancedSpeed,
                        eraseUserdata = eraseUserdata,
                        tflash = tflashMode,
                        repartition = repartitionMode,
                        autoRepartitionCsc = autoRepartitionCsc,
                        abSlot = selectedAbSlot,
                        pitOverrideUri = customPitFile?.uri,
                        excludedPartitionKeys = excludedPartitionKeys.filterValues { it }.keys.toSet()
                    )

                fun startDownloadModeFlashConfirmed() {
                    val dl = activeDownloadMode ?: return
                    val selectedInputs = collectSelectedSlotInputs()
                    if (selectedInputs.isEmpty()) return
                    val options = buildCurrentFlashOptions()

                    scope.launch {
                        resetOperationCancellation()
                        isBusy = true
                        progressFraction = 0f
                        progressLabel = s.processing
                        FlashForegroundService.update(
                            this@MainActivity,
                            s.notifFlashTitle,
                            s.notifFlashKeepConnected,
                            1
                        )
                        var lastNotifPct = -1
                        try {
                            withContext(Dispatchers.IO) {
                                dl.ensureHandshake({ addLog(it) }, enhancedSpeed = options.enhancedSpeed)
                                val pit = pitEntries.ifEmpty {
                                    dl.dumpPit { addLog(it) }.also { loaded ->
                                        runOnUiThread { pitEntries = loaded }
                                    }
                                }
                                dl.flashSlots(
                                    resolver = contentResolver,
                                    slots = selectedInputs,
                                    pit = pit,
                                    options = options,
                                    onLog = { addLog(it) },
                                    onProgress = { sent, total, label ->
                                        val frac = if (total > 0L) sent.toFloat() / total.toFloat() else 0f
                                        val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                        if (pct != lastNotifPct) {
                                            lastNotifPct = pct
                                            FlashForegroundService.update(
                                                this@MainActivity,
                                                "${s.notifFlashTitle} ($pct%)",
                                                "$label — ${s.notifFlashKeepConnected}",
                                                pct
                                            )
                                        }
                                        runOnUiThread {
                                            if (!operationCancelled) {
                                                progressFraction = frac.coerceIn(0f, 1f)
                                                progressLabel = "$label (${formatBytes(sent)} / ${formatBytes(total)})"
                                            }
                                        }
                                    },
                                    isCancelled = { operationCancelled }
                                )
                            }
                            progressFraction = 1f
                            isStatusError = false
                            statusMessage = s.flashPassMsg
                        } catch (_: CancellationException) {
                            addLog(s.operationCancelledMsg)
                            progressFraction = 0f
                            progressLabel = ""
                            isStatusError = false
                            statusMessage = s.operationCancelledMsg
                        } catch (e: Exception) {
                            addLog("Flash error: ${e.message}")
                            progressFraction = 0f
                            progressLabel = ""
                            isStatusError = true
                            statusMessage = e.message ?: "Flash Error"
                        } finally {
                            FlashForegroundService.stop(this@MainActivity)
                            resetOperationCancellation()
                            isBusy = false
                        }
                    }
                }

                fun startMultiTargetHubFlashConfirmed() {
                    val mgr = usbManager ?: return
                    val selectedInputs = collectSelectedSlotInputs()
                    if (selectedInputs.isEmpty()) return
                    val usbTargets = attachedDevices.filter {
                        NativeUsbCore.detectProtocol(it) == DetectedProtocol.DOWNLOAD_MODE
                    }
                    if (usbTargets.size < 2) return
                    val unpermitted = usbTargets.firstOrNull { dev ->
                        !runCatching { mgr.hasPermission(dev) }.getOrDefault(false)
                    }
                    if (unpermitted != null) {
                        addLog("نیاز به تایید مجوز USB برای ${NativeUsbCore.describeDevice(unpermitted)} جهت فلش چنددستگاهی.")
                        requestPermissionAndConnect(unpermitted)
                        return
                    }
                    val options = buildCurrentFlashOptions()

                    scope.launch {
                        resetOperationCancellation()
                        isBusy = true
                        progressFraction = 0f
                        progressLabel = s.flashAllUsbBtn(usbTargets.size)
                        multiTargetStatuses.clear()
                        usbTargets.forEach { dev ->
                            multiTargetStatuses[NativeUsbCore.describeDevice(dev)] = "Queued..."
                        }
                        FlashForegroundService.update(
                            this@MainActivity,
                            s.flashAllUsbBtn(usbTargets.size),
                            s.notifFlashKeepConnected,
                            1
                        )
                        val progressMap = mutableMapOf<String, Float>()
                        try {
                            val errors = withContext(Dispatchers.IO) {
                                val failureList = mutableListOf<String>()
                                coroutineScope {
                                    usbTargets.map { dev ->
                                        val tag = NativeUsbCore.describeDevice(dev)
                                        async(Dispatchers.IO) {
                                            var extraBinding: UsbBinding? = null
                                            try {
                                                val currentDl = activeDownloadMode
                                                val activeMatches =
                                                    activeBinding?.device?.deviceId == dev.deviceId && currentDl != null
                                                val dl = if (activeMatches && currentDl != null) {
                                                    currentDl
                                                } else {
                                                    val b = NativeUsbCore.bindDevice(mgr, dev) { addLog("[$tag] $it") }
                                                    extraBinding = b
                                                    DownloadModeProtocol(b)
                                                }
                                                dl.ensureHandshake({ addLog("[$tag] $it") }, enhancedSpeed = options.enhancedSpeed)
                                                val targetPit = dl.dumpPit { addLog("[$tag] $it") }
                                                dl.flashSlots(
                                                    resolver = contentResolver,
                                                    slots = selectedInputs,
                                                    pit = targetPit,
                                                    options = options,
                                                    onLog = { addLog("[$tag] $it") },
                                                    onProgress = { sent, total, label ->
                                                        val frac = if (total > 0L) (sent.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                                        val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                                        runOnUiThread {
                                                            multiTargetStatuses[tag] = "$pct% · $label"
                                                            progressMap[tag] = frac
                                                            if (!operationCancelled) {
                                                                val avg = if (progressMap.isNotEmpty()) progressMap.values.average().toFloat() else frac
                                                                progressFraction = avg.coerceIn(0f, 1f)
                                                                progressLabel = "${usbTargets.size} Targets · ${(avg * 100).toInt()}%"
                                                            }
                                                        }
                                                    },
                                                    isCancelled = { operationCancelled }
                                                )
                                                runOnUiThread { multiTargetStatuses[tag] = "PASS!" }
                                            } catch (_: CancellationException) {
                                                addLog("[$tag] ${s.operationCancelledMsg}")
                                                runOnUiThread { multiTargetStatuses[tag] = "Cancelled" }
                                            } catch (e: Exception) {
                                                val msg = e.message ?: "Error"
                                                addLog("[$tag] Multi-flash error: $msg")
                                                synchronized(failureList) { failureList.add("$tag: $msg") }
                                                runOnUiThread { multiTargetStatuses[tag] = "Error: $msg" }
                                            } finally {
                                                extraBinding?.close()
                                            }
                                        }
                                    }.awaitAll()
                                }
                                failureList
                            }
                            if (operationCancelled) {
                                progressFraction = 0f
                                progressLabel = ""
                                isStatusError = false
                                statusMessage = s.operationCancelledMsg
                            } else if (errors.isEmpty()) {
                                progressFraction = 1f
                                isStatusError = false
                                statusMessage = s.flashPassMsg
                            } else {
                                progressFraction = 0f
                                progressLabel = ""
                                isStatusError = true
                                statusMessage = errors.first()
                            }
                        } finally {
                            FlashForegroundService.stop(this@MainActivity)
                            resetOperationCancellation()
                            isBusy = false
                        }
                    }
                }

                if (showDangerousFlashConfirm) {
                    val activeFlags = buildList {
                        if (eraseUserdata) add("• ${s.eraseUserdataLabel}")
                        if (tflashMode) add("• ${s.tflashLabel}")
                        if (repartitionMode || customPitFile != null) add("• ${s.repartitionLabel}")
                        if (autoRepartitionCsc) add("• ${s.autoRepartitionCscLabel}")
                    }.joinToString("\n")
                    AlertDialog(
                        onDismissRequest = { showDangerousFlashConfirm = false },
                        containerColor = Color(0xFF111827),
                        titleContentColor = Color.White,
                        textContentColor = Color(0xFFCBD5E1),
                        icon = {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(30.dp)
                            )
                        },
                        title = { Text(s.flashDangerConfirmTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                        text = { Text(activeFlags, fontSize = 13.sp, lineHeight = 20.sp) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showDangerousFlashConfirm = false
                                    if (pendingMultiTargetFlash) {
                                        startMultiTargetHubFlashConfirmed()
                                    } else {
                                        startDownloadModeFlashConfirmed()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                            ) {
                                Text(s.flashDangerConfirmBtn)
                            }
                        },
                        dismissButton = {
                            OutlinedButton(onClick = { showDangerousFlashConfirm = false }) {
                                Text(s.closeBtn)
                            }
                        }
                    )
                }

                fun handleBridgeAction(act: InAppBridgeAction) {
                    when (act) {
                        InAppBridgeAction.OPEN_DOWNLOAD_MODE -> {
                            selectedTab = 0
                            flashSubTab = 0
                        }
                        InAppBridgeAction.OPEN_MULTI_BRAND_FLASH,
                        InAppBridgeAction.OPEN_HUAWEI_MODULE -> {
                            selectedTab = 0
                            flashSubTab = 1
                        }
                        InAppBridgeAction.OPEN_CHIPSET_UNBRICK -> {
                            selectedTab = 0
                            flashSubTab = 2
                        }
                        InAppBridgeAction.OPEN_RECOVERY_ROM_FINDER -> {
                            selectedTab = 0
                            flashSubTab = 3
                        }
                        InAppBridgeAction.OPEN_PAYLOAD_PARSERS -> {
                            selectedTab = 0
                            flashSubTab = 4
                        }
                        InAppBridgeAction.OPEN_ADB_FASTBOOT -> {
                            selectedTab = 1
                            adbToolsSubTab = 0
                        }
                        InAppBridgeAction.OPEN_SAM_CSC -> {
                            selectedTab = 0
                            flashSubTab = 5
                        }
                        InAppBridgeAction.OPEN_OTG_MONITOR -> {
                            selectedTab = 1
                            adbToolsSubTab = 1
                        }
                        InAppBridgeAction.OPEN_SPLIT_DEBLOAT_DIAG -> {
                            selectedTab = 1
                            adbToolsSubTab = 2
                        }
                        InAppBridgeAction.OPEN_PEER_LINK -> {
                            selectedTab = 1
                            adbToolsSubTab = 3
                        }
                        InAppBridgeAction.OPEN_ROOT_QUEUE -> {
                            selectedTab = 2
                            rootToolkitSubTab = 0
                        }
                    }
                }

                val onSwitchSamsungToAtModemAction: () -> Unit = switchAt@{
                    if (isBusy) return@switchAt
                    val dev = activeBinding?.device ?: return@switchAt
                    connectToDevice(dev, protocolOverride = DetectedProtocol.SAMSUNG_AT_MODEM)
                }

                val onReadSamAtInfoAction: () -> Unit = readAt@{
                    if (isBusy) return@readAt
                    val modem = activeAtModem ?: return@readAt
                    isBusy = true
                    scope.launch {
                        try {
                            val info = withContext(Dispatchers.IO) { modem.probeDeviceInfo { addLog(it) } }
                            samAtInfo = info
                            isStatusError = false
                            statusMessage = "Samsung AT — ${info.model.ifBlank { "OK" }} (CSC=${info.cscCode.ifBlank { "?" }})"
                        } catch (e: Exception) {
                            addLog("Samsung AT error: ${e.message}")
                            isStatusError = true
                            statusMessage = e.message ?: "Samsung AT Error"
                        } finally {
                            isBusy = false
                        }
                    }
                }

                val onChangeSamCscAction: (String) -> Unit = { targetCsc ->
                    if (!isBusy) {
                        val modem = activeAtModem
                        if (modem != null) {
                            isBusy = true
                            scope.launch {
                                try {
                                    val updated = withContext(Dispatchers.IO) { modem.changeCsc(targetCsc) { addLog(it) } }
                                    val refreshed = withContext(Dispatchers.IO) {
                                        runCatching { modem.probeDeviceInfo { addLog(it) } }.getOrNull()
                                    }
                                    if (refreshed != null) samAtInfo = refreshed
                                    isStatusError = false
                                    statusMessage = s.samCscChangedMsg(updated)
                                } catch (e: Exception) {
                                    addLog("Samsung CSC error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Samsung CSC Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        }
                    }
                }

                val onRebootSamAtAction: () -> Unit = rebootAt@{
                    if (isBusy) return@rebootAt
                    val modem = activeAtModem ?: return@rebootAt
                    isBusy = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { modem.rebootDevice { addLog(it) } }
                            isStatusError = false
                            statusMessage = s.adbRebootSent("System (AT+CFUN=1,1)")
                        } catch (e: Exception) {
                            addLog("Samsung AT reboot error: ${e.message}")
                            isStatusError = true
                            statusMessage = e.message ?: "AT Reboot Error"
                        } finally {
                            isBusy = false
                        }
                    }
                }

                val onInspectShellCscAction: () -> Unit = inspectCsc@{
                    if (isBusy) return@inspectCsc
                    val adb = activeAdb?.takeIf { !adbModeState.equals("sideload", ignoreCase = true) }
                    val canUseShizuku = shizukuStatusState.isReady
                    if (adb == null && !canUseShizuku) {
                        isStatusError = true
                        statusMessage = if (currentLanguage.isRtl) {
                            "برای خواندن بدون روت لیست CSC، Shizuku را فعال کنید یا گوشی را با OTG ADB وصل نمایید."
                        } else {
                            "Enable Shizuku or connect target device over OTG ADB first."
                        }
                        return@inspectCsc
                    }
                    isBusy = true
                    scope.launch {
                        try {
                            val report = withContext(Dispatchers.IO) {
                                if (adb != null) {
                                    SamsungCscEngine.inspectViaShell(
                                        sourceLabel = "OTG ADB",
                                        execShell = { cmd -> adb.shell(cmd, timeoutMs = 15000) },
                                        onLog = { addLog(it) }
                                    )
                                } else {
                                    SamsungCscEngine.inspectViaShell(
                                        sourceLabel = "Shizuku (No Root)",
                                        execShell = { cmd -> ShizukuEngine.execShell(this@MainActivity, cmd, 15L).combined },
                                        onLog = { addLog(it) }
                                    )
                                }
                            }
                            shellCscReport = report
                            isStatusError = false
                            statusMessage = if (currentLanguage.isRtl) {
                                "CSC فعلی: ${report.activeCsc.ifBlank { "?" }} (${report.availableFirmwareCscs.size} کد رام شناسایی شد) ✅"
                            } else {
                                "Active CSC: ${report.activeCsc.ifBlank { "?" }} (${report.availableFirmwareCscs.size} firmware CSCs found) ✅"
                            }
                        } catch (e: Exception) {
                            addLog("Shell CSC inspect error: ${e.message}")
                            isStatusError = true
                            statusMessage = e.message ?: "CSC Inspect Error"
                        } finally {
                            isBusy = false
                        }
                    }
                }

                val onLaunchPreconfigAction: () -> Unit = launchPre@{
                    if (isBusy) return@launchPre
                    val adb = activeAdb?.takeIf { !adbModeState.equals("sideload", ignoreCase = true) }
                    val canUseShizuku = shizukuStatusState.isReady
                    if (adb == null && !canUseShizuku) {
                        isStatusError = true
                        statusMessage = if (currentLanguage.isRtl) {
                            "برای اجرای Preconfig، Shizuku یا OTG ADB لازم است."
                        } else {
                            "Shizuku or OTG ADB is required to launch Preconfig."
                        }
                        return@launchPre
                    }
                    isBusy = true
                    scope.launch {
                        try {
                            val (ok, raw) = withContext(Dispatchers.IO) {
                                if (adb != null) {
                                    SamsungCscEngine.launchPreconfigViaShell(
                                        sourceLabel = "OTG ADB",
                                        execShell = { cmd -> adb.shell(cmd, timeoutMs = 12000) },
                                        onLog = { addLog(it) }
                                    )
                                } else {
                                    SamsungCscEngine.launchPreconfigViaShell(
                                        sourceLabel = "Shizuku (No Root)",
                                        execShell = { cmd -> ShizukuEngine.execShell(this@MainActivity, cmd, 12L).combined },
                                        onLog = { addLog(it) }
                                    )
                                }
                            }
                            isStatusError = !ok
                            statusMessage = if (ok) {
                                if (currentLanguage.isRtl) {
                                    "منوی مخفی تغییر CSC (Preconfig) باز شد ✅"
                                } else {
                                    "Samsung Preconfig CSC menu launched ✅"
                                }
                            } else {
                                if (currentLanguage.isRtl) {
                                    "پکیج Preconfig در این رام محدود یا حذف شده است؛ از مودم AT با کابل OTG یا کد *#272*IMEI# استفاده کنید (${raw.take(80)})."
                                } else {
                                    "Preconfig activity is restricted on this firmware; use USB OTG AT Modem or *#272*IMEI#."
                                }
                            }
                        } catch (e: Exception) {
                            addLog("Preconfig launch error: ${e.message}")
                            isStatusError = true
                            statusMessage = e.message ?: "Preconfig Error"
                        } finally {
                            isBusy = false
                        }
                    }
                }

                val canSwitchSamsungToAtModemState = activeAtModem == null && activeBinding?.device?.vendorId == 0x04E8

                val flashScrollStates = remember { List(6) { ScrollState(0) } }
                val adbScrollStates = remember { List(4) { ScrollState(0) } }

                KeepAliveTabHost(
                    selectedKey = selectedTab,
                    keys = listOf(0, 1, 2, 3, 4, 5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { tabKey ->
                    when (tabKey) {
                    0 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(flashScrollStates[flashSubTab.coerceIn(0, 5)]),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UsbConnectionCard(
                            s = s,
                            enhancedSpeed = enhancedSpeed,
                            onBrowseUsbFlash = { safFolderPicker.launch(null) }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0 to (if (currentLanguage.isRtl) "سامسونگ (5 فایل)" else "Samsung (5-File)"),
                                5 to (if (currentLanguage.isRtl) "تغییر CSC (بدون روت)" else "Change CSC (No Root)"),
                                1 to (if (currentLanguage.isRtl) "سایر برندها و هواوی" else "Multi-Brand & Huawei"),
                                2 to (if (currentLanguage.isRtl) "آنبریک EDL / MTK" else "EDL / MTK Unbrick"),
                                3 to (if (currentLanguage.isRtl) "کتابخانه رام و ریکاوری" else "ROM & Recovery Lib"),
                                4 to (if (currentLanguage.isRtl) "استخراج OTA و هش" else "Payload & Parsers")
                            ).forEach { (idx, label) ->
                                SubSectionButton(
                                    label = label,
                                    selected = flashSubTab == idx,
                                    onClick = { flashSubTab = idx },
                                    modifier = Modifier.width(142.dp)
                                )
                            }
                        }

                        KeepAliveInlineSwitch(
                            selectedKey = flashSubTab.coerceIn(0, 5),
                            keys = listOf(0, 1, 2, 3, 4, 5),
                            modifier = Modifier.fillMaxWidth()
                        ) { fSubKey ->
                            when (fSubKey) {
                            0 -> DownloadModeFourFileTab(
                                s = s,
                        slotFiles = slotFiles,
                        onBrowseUsbFlash = { safFolderPicker.launch(null) },
                        postFlashRebootMode = postFlashRebootMode,
                        onPostFlashRebootModeChange = { postFlashRebootMode = it },
                        verifyMd5 = verifyMd5,
                        onVerifyMd5Change = { verifyMd5 = it },
                        enhancedSpeed = enhancedSpeed,
                        onEnhancedSpeedChange = { enhancedSpeed = it },
                        autoRepartitionCsc = autoRepartitionCsc,
                        onAutoRepartitionCscChange = { autoRepartitionCsc = it },
                        eraseUserdata = eraseUserdata,
                        onEraseUserdataChange = { eraseUserdata = it },
                        tflashMode = tflashMode,
                        onTflashModeChange = { tflashMode = it },
                        repartitionMode = repartitionMode,
                        onRepartitionModeChange = { repartitionMode = it },
                        abSlot = selectedAbSlot,
                        onAbSlotChange = {
                            selectedAbSlot = it
                            scannedPartitions = emptyList()
                            excludedPartitionKeys.clear()
                        },
                        customPitFile = customPitFile,
                        onPickPitFile = { pitPicker.launch(arrayOf("*/*")) },
                        onClearPitFile = { customPitFile = null },
                        scannedPartitions = scannedPartitions,
                        excludedPartitionKeys = excludedPartitionKeys,
                        onTogglePartition = { key, included ->
                            if (included) {
                                excludedPartitionKeys.remove(key)
                            } else {
                                excludedPartitionKeys[key] = true
                            }
                        },
                        onPickSlot = { key ->
                            pickingSlotKey = key
                            slotPicker.launch(arrayOf("*/*"))
                        },
                        onToggleSlot = { key, enabled ->
                            slotFiles[key]?.let { slotFiles[key] = it.copy(enabled = enabled) }
                            scannedPartitions = emptyList()
                            excludedPartitionKeys.clear()
                        },
                        onClearSlot = { key ->
                            slotFiles.remove(key)
                            scannedPartitions = emptyList()
                            excludedPartitionKeys.clear()
                        },
                        onClearAllSlots = {
                            slotFiles.clear()
                            customPitFile = null
                            scannedPartitions = emptyList()
                            excludedPartitionKeys.clear()
                            addLog("تمام اسلات‌ها و فایل‌های انتخاب‌شده پاک شدند.")
                        },
                        onReadPit = {
                            val dl = activeDownloadMode ?: return@DownloadModeFourFileTab
                            scope.launch {
                                isBusy = true
                                progressLabel = s.readPitBtn
                                try {
                                    val entries = withContext(Dispatchers.IO) {
                                        dl.ensureHandshake({ addLog(it) }, enhancedSpeed = enhancedSpeed)
                                        val list = dl.dumpPit { addLog(it) }
                                        runCatching { dl.endSessionOnly { addLog(it) } }
                                        list
                                    }
                                    pitEntries = entries
                                    statusMessage = s.pitTableTitle(entries.size)
                                } catch (e: Exception) {
                                    addLog("PIT error: ${e.message}")
                                    statusMessage = e.message ?: "PIT Error"
                                } finally {
                                    isBusy = false
                                    progressLabel = ""
                                }
                            }
                        },
                        onInspectPartitions = {
                            val dl = activeDownloadMode ?: return@DownloadModeFourFileTab
                            val selectedInputs = collectSelectedSlotInputs()
                            if (selectedInputs.isEmpty()) return@DownloadModeFourFileTab
                            scope.launch {
                                isBusy = true
                                progressLabel = s.inspectPartitionsBtn
                                try {
                                    val list = withContext(Dispatchers.IO) {
                                        val pit = pitEntries.ifEmpty {
                                            dl.ensureHandshake({ addLog(it) }, enhancedSpeed = enhancedSpeed)
                                            val dumped = dl.dumpPit { addLog(it) }
                                            runCatching { dl.endSessionOnly { addLog(it) } }
                                            runOnUiThread { pitEntries = dumped }
                                            dumped
                                        }
                                        dl.previewPartitions(contentResolver, selectedInputs, pit, selectedAbSlot) {
                                            addLog(it)
                                        }
                                    }
                                    scannedPartitions = list
                                    excludedPartitionKeys.clear()
                                    statusMessage = s.partitionsSelectedTitle(list.size, list.size)
                                } catch (e: Exception) {
                                    addLog("Scan partitions error: ${e.message}")
                                    statusMessage = e.message ?: "Scan Error"
                                } finally {
                                    isBusy = false
                                    progressLabel = ""
                                }
                            }
                        },
                        onRebootDevice = {
                            val dl = activeDownloadMode ?: return@DownloadModeFourFileTab
                            scope.launch {
                                isBusy = true
                                try {
                                    withContext(Dispatchers.IO) { dl.rebootDevice { addLog(it) } }
                                    statusMessage = s.rebootDeviceSentMsg
                                } catch (e: Exception) {
                                    addLog("Reboot error: ${e.message}")
                                    statusMessage = e.message ?: "Reboot Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onRedownloadDevice = {
                            val dl = activeDownloadMode ?: return@DownloadModeFourFileTab
                            scope.launch {
                                isBusy = true
                                try {
                                    withContext(Dispatchers.IO) { dl.rebootToDownloadMode { addLog(it) } }
                                    statusMessage = s.rebootDeviceSentMsg
                                } catch (e: Exception) {
                                    addLog("Redownload error: ${e.message}")
                                    statusMessage = e.message ?: "Redownload Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onShutdownDevice = {
                            val dl = activeDownloadMode ?: return@DownloadModeFourFileTab
                            scope.launch {
                                isBusy = true
                                try {
                                    withContext(Dispatchers.IO) { dl.shutdownDevice { addLog(it) } }
                                    statusMessage = s.rebootDeviceSentMsg
                                } catch (e: Exception) {
                                    addLog("Shutdown error: ${e.message}")
                                    statusMessage = e.message ?: "Shutdown Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onStartFlash = {
                            pendingMultiTargetFlash = false
                            if (eraseUserdata || tflashMode || repartitionMode || customPitFile != null) {
                                showDangerousFlashConfirm = true
                            } else {
                                startDownloadModeFlashConfirmed()
                            }
                        },
                            onFlashAllUsb = {
                                pendingMultiTargetFlash = true
                                if (eraseUserdata || tflashMode || repartitionMode || customPitFile != null) {
                                    showDangerousFlashConfirm = true
                                } else {
                                    startMultiTargetHubFlashConfirmed()
                                }
                            }
                        )

                            1 -> {
                                MultiBrandFlasherCard(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    targetFastbootReady = activeFastboot != null,
                                    selectedBrand = selectedBrandProfile,
                                    onSelectBrand = { selectedBrandProfile = it },
                                    lowLevelProbe = lowLevelProbeResult,
                                    fastbootAllVars = fastbootAllVars,
                                    onReadFastbootAllVars = {
                                        if (isBusy) return@MultiBrandFlasherCard
                                        val fb = activeFastboot
                                        if (fb != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val vars = withContext(Dispatchers.IO) {
                                                        fb.readAllVariables { addLog(it) }
                                                    }
                                                    fastbootAllVars = vars
                                                    isStatusError = false
                                                    statusMessage = "getvar:all کامل شد (${vars.size} متغیر) ✅"
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "getvar:all Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    packageResult = brandPackageResult,
                                    packageSteps = brandPackageSteps,
                                    onPickPackage = { brandPackagePicker.launch(arrayOf("*/*")) },
                                    onClearPackage = {
                                        brandPackageUri = null
                                        brandPackageResult = null
                                        brandPackageSteps = emptyList()
                                    },
                                    onToggleStep = { stepId, checked ->
                                        brandPackageSteps = brandPackageSteps.map {
                                            if (it.id == stepId) it.copy(enabled = checked) else it
                                        }
                                    },
                                    onFlashPackage = {
                                        val fb = activeFastboot
                                        val pkgUri = brandPackageUri
                                        if (fb != null && pkgUri != null) {
                                            val snapshot = brandPackageSteps.toList()
                                            scope.launch {
                                                resetOperationCancellation()
                                                isBusy = true
                                                progressFraction = 0.02f
                                                progressLabel = "شروع فلش پکیج برند..."
                                                FlashForegroundService.update(
                                                    this@MainActivity,
                                                    "Multi-Brand Fastboot Flash",
                                                    s.notifFlashKeepConnected,
                                                    1
                                                )
                                                var lastPct = -1
                                                try {
                                                    val doneCount = withContext(Dispatchers.IO) {
                                                        UniversalBrandProtocol.flashPackageStepsOverOtg(
                                                            resolver = contentResolver,
                                                            archiveUri = pkgUri,
                                                            steps = snapshot,
                                                            fastboot = fb,
                                                            cacheDir = cacheDir,
                                                            onLog = { addLog(it) },
                                                            onProgress = { idx, totalSteps, sent, totalBytes, lbl ->
                                                                val stepFrac = if (totalBytes > 0L) sent.toFloat() / totalBytes.toFloat() else 0f
                                                                val overall = ((idx.toFloat() + stepFrac) / maxOf(1, totalSteps).toFloat()).coerceIn(0.01f, 1f)
                                                                val pct = (overall * 100f).toInt().coerceIn(0, 100)
                                                                if (pct != lastPct) {
                                                                    lastPct = pct
                                                                    FlashForegroundService.update(
                                                                        this@MainActivity,
                                                                        "[${idx + 1}/$totalSteps] $lbl",
                                                                        s.notifFlashKeepConnected,
                                                                        pct
                                                                    )
                                                                }
                                                                runOnUiThread {
                                                                    if (!operationCancelled) {
                                                                        progressFraction = overall
                                                                        progressLabel = "[${idx + 1}/$totalSteps] $lbl"
                                                                    }
                                                                }
                                                            },
                                                            isCancelled = { operationCancelled }
                                                        )
                                                    }
                                                    progressFraction = 1f
                                                    isStatusError = false
                                                    statusMessage = "پکیج برند با موفقیت فلش شد ($doneCount مرحله ✅)"
                                                } catch (_: CancellationException) {
                                                    addLog(s.operationCancelledMsg)
                                                    progressFraction = 0f
                                                    statusMessage = s.operationCancelledMsg
                                                } catch (e: Exception) {
                                                    addLog("Brand Package Flash Error: ${e.message}")
                                                    progressFraction = 0f
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Brand Flash Error"
                                                } finally {
                                                    FlashForegroundService.stop(this@MainActivity)
                                                    resetOperationCancellation()
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onRunOemCommand = { cmd ->
                                        if (isBusy) return@MultiBrandFlasherCard
                                        val fb = activeFastboot
                                        if (fb != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val res = withContext(Dispatchers.IO) {
                                                        if (cmd.trim().equals("getvar:all", ignoreCase = true)) {
                                                            val vars = fb.readAllVariables { addLog(it) }
                                                            runOnUiThread { fastbootAllVars = vars }
                                                            com.otgflashtool.app.protocol.FastbootResult(
                                                                status = if (vars.isNotEmpty()) "OKAY" else "FAIL",
                                                                message = "${vars.size} vars read",
                                                                infoLines = emptyList()
                                                            )
                                                        } else {
                                                            fb.smartExecuteBootloaderCommand(cmd, timeoutMs = 25000) { addLog(it) }
                                                        }
                                                    }
                                                    if (res.status == "OKAY") {
                                                        isStatusError = false
                                                        statusMessage = "OKAY: ${res.message.ifBlank { cmd }}"
                                                    } else {
                                                        isStatusError = true
                                                        statusMessage = "${res.status}: ${res.message}"
                                                    }
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Fastboot OEM Error"
                                                    addLog("Fastboot OEM Error: ${e.message}")
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    formatBytes = ::formatBytes
                                )

                                HuaweiServiceCard(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    targetFastbootReady = activeFastboot != null,
                                    targetAdbReady = activeAdb != null,
                                    huaweiFbInfo = huaweiFbInfo,
                                    huaweiUpdateEntries = huaweiUpdateEntries,
                                    huaweiUpdateFileName = huaweiUpdateFileName,
                                    onReadHuaweiFastbootInfo = {
                                        val fb = activeFastboot
                                        if (fb != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val info = withContext(Dispatchers.IO) {
                                                        HuaweiHonorProtocol.readFastbootHuaweiInfo(fb) { addLog(it) }
                                                    }
                                                    huaweiFbInfo = info
                                                    isStatusError = false
                                                    statusMessage = "اطلاعات Huawei/Honor خوانده شد: ${info.model.ifBlank { "OK" }}"
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Huawei Fastboot Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onSendHuaweiUnlockCode = { code, relock ->
                                        val fb = activeFastboot
                                        if (fb != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val res = withContext(Dispatchers.IO) {
                                                        HuaweiHonorProtocol.sendHuaweiUnlockCode(fb, code, relock) { addLog(it) }
                                                    }
                                                    isStatusError = false
                                                    statusMessage = res
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Huawei Unlock Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onPickHuaweiUpdateApp = { huaweiUpdatePicker.launch(arrayOf("*/*")) },
                                    onExtractHuaweiEntry = { entry ->
                                        pendingHuaweiExtractEntry = entry
                                        huaweiExtractCreateLauncher.launch("${entry.fastbootPartitionHint}.img")
                                    },
                                    onSendHuaweiEntryToFastboot = { entry ->
                                        val fb = activeFastboot
                                        val srcUri = huaweiUpdateUri
                                        if (fb != null && srcUri != null) {
                                            scope.launch {
                                                resetOperationCancellation()
                                                isBusy = true
                                                progressFraction = 0.05f
                                                progressLabel = "استخراج و فلش ${entry.fastbootPartitionHint}..."
                                                FlashForegroundService.update(
                                                    this@MainActivity,
                                                    "Huawei Flash ${entry.fastbootPartitionHint}",
                                                    s.notifFlashKeepConnected,
                                                    1
                                                )
                                                try {
                                                    val tempImg = java.io.File(cacheDir, "hw_part_${entry.fastbootPartitionHint}.img")
                                                    withContext(Dispatchers.IO) {
                                                        try {
                                                            HuaweiHonorProtocol.extractEntryToUri(
                                                                resolver = contentResolver,
                                                                sourceUri = srcUri,
                                                                entry = entry,
                                                                destUri = Uri.fromFile(tempImg),
                                                                onProgress = { d, t ->
                                                                    val f = if (t > 0L) (d.toFloat() / t.toFloat()) * 0.45f else 0.2f
                                                                    runOnUiThread {
                                                                        if (!operationCancelled) {
                                                                            progressFraction = f.coerceIn(0.02f, 0.45f)
                                                                        }
                                                                    }
                                                                },
                                                                isCancelled = { operationCancelled }
                                                            )
                                                            fb.flashUri(
                                                                resolver = contentResolver,
                                                                partition = entry.fastbootPartitionHint,
                                                                uri = Uri.fromFile(tempImg),
                                                                fileName = tempImg.name,
                                                                fileSize = tempImg.length(),
                                                                onLog = { addLog(it) },
                                                                onProgress = { sent, tot ->
                                                                    val f = 0.45f + (sent.toFloat() / maxOf(tot, 1L)) * 0.55f
                                                                    runOnUiThread {
                                                                        if (!operationCancelled) {
                                                                            progressFraction = f.coerceIn(0.45f, 1f)
                                                                        }
                                                                    }
                                                                },
                                                                isCancelled = { operationCancelled }
                                                            )
                                                        } finally {
                                                            runCatching { tempImg.delete() }
                                                        }
                                                    }
                                                    progressFraction = 1f
                                                    isStatusError = false
                                                    statusMessage = "پارتیشن ${entry.fastbootPartitionHint} هواوی فلش شد ✅"
                                                } catch (_: CancellationException) {
                                                    addLog(s.operationCancelledMsg)
                                                    progressFraction = 0f
                                                    statusMessage = s.operationCancelledMsg
                                                } catch (e: Exception) {
                                                    addLog("Huawei Fastboot Flash Error: ${e.message}")
                                                    progressFraction = 0f
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Huawei Flash Error"
                                                } finally {
                                                    FlashForegroundService.stop(this@MainActivity)
                                                    resetOperationCancellation()
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onHuaweiAdbShortcut = { mode ->
                                        val adb = activeAdb
                                        if (adb != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    withContext(Dispatchers.IO) { adb.reboot(mode) }
                                                    isStatusError = false
                                                    statusMessage = "دستور انتقال هواوی به $mode ارسال شد ✅"
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Huawei ADB Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    formatBytes = ::formatBytes
                                )
                            }

                            2 -> {
                                ProTargetScopeCard(
                                    isFa = currentLanguage.isRtl,
                                    onTargetOtg = proTargetOtg,
                                    onTargetOtgChange = { proTargetOtg = it }
                                )
                                ChipsetUnbrickCard(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    lowLevelProbe = lowLevelProbeResult,
                                    edlStorageReport = edlStorageReport,
                                    edlRawSteps = edlRawSteps,
                                    mtkScatterParts = mtkScatterParts,
                                    onUploadFirehose = {
                                        if (activeBinding?.protocol != DetectedProtocol.EDL_9008) {
                                            isStatusError = true
                                            statusMessage = "ابتدا گوشی را در حالت Qualcomm EDL 9008 (05C6:9008) متصل کنید."
                                        } else {
                                            edlFirehosePicker.launch(arrayOf("*/*"))
                                        }
                                    },
                                    onProbeFirehoseStorage = { memType ->
                                        val binding = activeBinding
                                        if (binding == null || binding.protocol != DetectedProtocol.EDL_9008) {
                                            isStatusError = true
                                            statusMessage = "دستگاه در حالت EDL 9008 متصل نیست."
                                        } else {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val report = withContext(Dispatchers.IO) {
                                                        ChipsetUnbrickEngine.firehoseConfigureAndProbeStorage(
                                                            binding = binding,
                                                            memoryType = memType,
                                                            onLog = { addLog(it) }
                                                        )
                                                    }
                                                    edlStorageReport = report
                                                    isStatusError = false
                                                    statusMessage = "اطلاعات حافظه Firehose دریافت شد ✅"
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Firehose Probe Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onPickRawProgramXml = { edlRawProgramPicker.launch(arrayOf("*/*")) },
                                    onSyncMtkBrom = {
                                        val binding = activeBinding
                                        if (binding == null || binding.protocol != DetectedProtocol.MTK_BROM) {
                                            isStatusError = true
                                            statusMessage = "ابتدا گوشی MediaTek را در حالت BROM / Preloader متصل کنید."
                                        } else {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val info = withContext(Dispatchers.IO) {
                                                        ChipsetUnbrickEngine.bromSyncAndInspect(
                                                            binding = binding,
                                                            onLog = { addLog(it) }
                                                        )
                                                    }
                                                    edlStorageReport = info
                                                    isStatusError = false
                                                    statusMessage = "همگام‌سازی MTK BROM / Preloader انجام شد ✅"
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "MTK BROM Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onRebootMtkPreloader = {
                                        scope.launch {
                                            isBusy = true
                                            try {
                                                val resMsg = withContext(Dispatchers.IO) {
                                                    val adb = activeAdb
                                                    val fb = activeFastboot
                                                    when {
                                                        proTargetOtg && adb != null -> {
                                                            addLog("OTG ADB -> reboot preloader...")
                                                            adb.reboot("preloader")
                                                            "دستور ریبوت به MTK Preloader از طریق OTG ADB ارسال شد ✅"
                                                        }
                                                        proTargetOtg && fb != null -> {
                                                            addLog("OTG Fastboot -> oem reboot-preloader...")
                                                            val r1 = fb.sendCommand("oem reboot-preloader")
                                                            if (r1.status != "OKAY") {
                                                                val r2 = fb.sendCommand("reboot-preloader")
                                                                if (r2.status != "OKAY") {
                                                                    throw IllegalStateException(
                                                                        r2.message.ifBlank { r1.message.ifBlank { "بوت‌لودر ریبوت Preloader را پشتیبانی نکرد." } }
                                                                    )
                                                                }
                                                            }
                                                            "دستور ریبوت به MTK Preloader در Fastboot اجرا شد ✅"
                                                        }
                                                        !proTargetOtg && (rootStatusState.isGranted || shizukuStatusState.isRootMode) -> {
                                                            val hMode = com.otgflashtool.app.tools.HybridTargetScope.HOST_LOCAL
                                                            HybridRecoveryEngine.executePowerAction(
                                                                context = this@MainActivity,
                                                                scope = hMode,
                                                                target = com.otgflashtool.app.tools.HybridPowerTarget.MTK_PRELOADER,
                                                                rootGranted = rootStatusState.isGranted,
                                                                activeAdb = null,
                                                                activeFastboot = null,
                                                                onLog = { addLog(it) }
                                                            )
                                                        }
                                                        proTargetOtg -> throw IllegalStateException("ابتدا گوشی دوم (MediaTek) را در حالت ADB یا Fastboot متصل کنید.")
                                                        else -> throw IllegalStateException("برای ریبوت این گوشی به Preloader، ابتدا Root Opt-In یا Shizuku Root را فعال کنید.")
                                                    }
                                                }
                                                isStatusError = false
                                                statusMessage = resMsg
                                            } catch (e: Exception) {
                                                addLog("MTK Preloader Reboot error: ${e.message}")
                                                isStatusError = true
                                                statusMessage = e.message ?: "MTK Preloader Error"
                                            } finally {
                                                isBusy = false
                                            }
                                        }
                                    },
                                    onPickMtkScatter = { mtkScatterPicker.launch(arrayOf("*/*")) }
                                )
                            }

                            3 -> {
                                val targetProfileLib = remember(activeAdb?.banner, fastbootInfo, samAtInfo) {
                                    CustomRomRecoveryEngine.buildTargetProfile(
                                        adbBanner = activeAdb?.banner.orEmpty(),
                                        fastbootProduct = fastbootInfo?.product.orEmpty(),
                                        fastbootSlot = fastbootInfo?.currentSlot.orEmpty(),
                                        samModel = samAtInfo?.model.orEmpty()
                                    )
                                }
                                RecoveryAndRomFinderSection(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    hostProfile = hostSpecProfile,
                                    usbTargetProfile = targetProfileLib,
                                    onlineCheckResult = onlineCheckResult,
                                    isCheckingOnline = isCheckingOnlineAvail,
                                    libraryArtifacts = libraryArtifacts,
                                    isFetchingLibrary = isFetchingLibrary,
                                    downloadedLibraryItems = downloadedLibraryItems,
                                    onCheckOnline = { codename ->
                                        if (!isCheckingOnlineAvail) {
                                            isCheckingOnlineAvail = true
                                            scope.launch {
                                                try {
                                                    val res = withContext(Dispatchers.IO) {
                                                        CustomRomRecoveryEngine.probeOnlineAvailability(codename)
                                                    }
                                                    onlineCheckResult = res
                                                    addLog("Online check [$codename]: TWRP=${res.twrpOfficial} · OFox=${res.orangeFoxOfficial} · Lineage=${res.lineageOfficial}")
                                                } finally {
                                                    isCheckingOnlineAvail = false
                                                }
                                            }
                                        }
                                    },
                                    onFetchLibraryArtifacts = { profile ->
                                        if (!isFetchingLibrary) {
                                            isFetchingLibrary = true
                                            scope.launch {
                                                try {
                                                    val items = withContext(Dispatchers.IO) {
                                                        FirmwareLibraryEngine.fetchLibraryDownloads(profile) { addLog(it) }
                                                    }
                                                    libraryArtifacts = items
                                                    addLog("کتابخانه دانلود [${profile.codename}]: ${items.size} فایل پیدا شد ✅")
                                                } catch (e: Exception) {
                                                    addLog("Library Fetch Error: ${e.message}")
                                                } finally {
                                                    isFetchingLibrary = false
                                                }
                                            }
                                        }
                                    },
                                    onDownloadLibraryArtifact = { artifact, codename ->
                                        if (!isBusy) {
                                            scope.launch {
                                                resetOperationCancellation()
                                                isBusy = true
                                                isStatusError = false
                                                progressFraction = 0.02f
                                                progressLabel = "دانلود ${artifact.fileName}..."
                                                statusMessage = "در حال دانلود ${artifact.fileName}..."
                                                FlashForegroundService.update(
                                                    this@MainActivity,
                                                    "Download: ${artifact.fileName}",
                                                    s.notifFlashKeepConnected,
                                                    1
                                                )
                                                var lastPct = -1
                                                try {
                                                    val saved = withContext(Dispatchers.IO) {
                                                        FirmwareLibraryEngine.downloadArtifactToDevice(
                                                            context = this@MainActivity,
                                                            artifact = artifact,
                                                            codename = codename,
                                                            onLog = { addLog(it) },
                                                            onProgress = { dl, tot ->
                                                                val frac = if (tot > 0L) (dl.toFloat() / tot.toFloat()).coerceIn(0.01f, 1f) else 0.25f
                                                                val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                                                if (pct != lastPct) {
                                                                    lastPct = pct
                                                                    FlashForegroundService.update(
                                                                        this@MainActivity,
                                                                        "Download: ${artifact.fileName} ($pct%)",
                                                                        s.notifFlashKeepConnected,
                                                                        pct
                                                                    )
                                                                }
                                                                runOnUiThread {
                                                                    if (!operationCancelled) {
                                                                        progressFraction = frac
                                                                        progressLabel = "${formatBytes(dl)} / ${formatBytes(tot)}"
                                                                    }
                                                                }
                                                            },
                                                            isCancelled = { operationCancelled }
                                                        )
                                                    }
                                                    val updated = listOf(saved) + downloadedLibraryItems.filterNot {
                                                        it.fileName == saved.fileName && it.codename == saved.codename
                                                    }
                                                    downloadedLibraryItems = updated
                                                    FirmwareLibraryEngine.saveDownloadedItems(this@MainActivity, updated)
                                                    progressFraction = 1f
                                                    progressLabel = "تکمیل شد ✅"
                                                    isStatusError = false
                                                    statusMessage = "${saved.fileName} دانلود و تایید شد ✅"
                                                } catch (_: CancellationException) {
                                                    isStatusError = false
                                                    statusMessage = s.operationCancelledMsg
                                                } catch (e: Exception) {
                                                    addLog("Download Error: ${e.message}")
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Download Error"
                                                } finally {
                                                    FlashForegroundService.stop(this@MainActivity)
                                                    resetOperationCancellation()
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onAddDownloadedToQueue = { item ->
                                        val qType = if (item.fileName.endsWith(".img", ignoreCase = true) ||
                                            item.fileName.endsWith(".tar", ignoreCase = true)
                                        ) {
                                            item.category.suggestedQueueType
                                        } else {
                                            RootEngine.classifyQueueFile(item.fileName)
                                        }
                                        queueItems.add(
                                            MultiFlashQueueItem(
                                                id = "lib_${System.currentTimeMillis()}_${item.fileName}",
                                                uri = Uri.parse(item.uriString),
                                                name = item.fileName,
                                                size = item.sizeBytes,
                                                type = qType,
                                                enabled = true
                                            )
                                        )
                                        selectedTab = 2
                                        rootToolkitSubTab = 0
                                        isStatusError = false
                                        statusMessage = "${item.fileName} به صف فلش چندگانه اضافه شد ✅"
                                        addLog("Library -> Multi-Queue: ${item.fileName}")
                                    },
                                    onRemoveDownloadedItem = { itemId ->
                                        val updated = downloadedLibraryItems.filterNot { it.id == itemId }
                                        downloadedLibraryItems = updated
                                        FirmwareLibraryEngine.saveDownloadedItems(this@MainActivity, updated)
                                    },
                                    onOpenWirelessNoOtgTab = {
                                        selectedTab = 0
                                        flashSubTab = 0
                                        wirelessPort = AdbProtocol.DEFAULT_WIRELESS_ADB_PORT.toString()
                                        showWirelessPanel = true
                                    },
                                    onOpenExternalUrl = { url -> openExternalUrl(url) },
                                    formatBytes = ::formatBytes
                                )
                            }

                            4 -> {
                                PayloadDumperCard(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    payloadResult = payloadResult,
                                    onPickPayloadSource = { payloadSourcePicker.launch(arrayOf("*/*")) },
                                    onExtractPayloadPartition = { part ->
                                        pendingPayloadPartition = part
                                        payloadExtractSaveLauncher.launch("${part.name}.img")
                                    },
                                    formatBytes = ::formatBytes
                                )
                                FirmwareParsersAndChecksumsCard(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    parsedPackageReport = parsedPackageReport,
                                    onPickFirmwareOrKernelPackage = { otgPackageInspectPicker.launch(arrayOf("*/*")) },
                                    onExtractPacEntry = { pacItem ->
                                        val srcUri = parsedPackageUri
                                        if (srcUri != null) {
                                            scope.launch {
                                                isBusy = true
                                                progressFraction = 0.25f
                                                progressLabel = "استخراج ${pacItem.fileName} از .pac..."
                                                try {
                                                    val savedPath = withContext(Dispatchers.IO) {
                                                        MultiAppToolboxEngine.extractUnisocPacEntry(
                                                            context = this@MainActivity,
                                                            pacUri = srcUri,
                                                            entry = pacItem
                                                        )
                                                    }
                                                    progressFraction = 1f
                                                    isStatusError = false
                                                    statusMessage = "${pacItem.fileName} در $savedPath ذخیره شد ✅"
                                                    addLog("PAC Extract ✅: $savedPath")
                                                } catch (e: Exception) {
                                                    addLog("PAC Extract Error: ${e.message}")
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "PAC Extract Error"
                                                } finally {
                                                    progressFraction = 0f
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    checksumReport = fileChecksumReport,
                                    onPickFileForChecksum = { checksumFilePicker.launch(arrayOf("*/*")) },
                                    usbDescriptorReport = usbDescriptorReport,
                                    onInspectAttachedUsbDescriptors = {
                                        refreshUsbDevices()
                                        val list = NativeUsbCore.listAttachedDevices(usbManager)
                                        if (list.isEmpty()) {
                                            usbDescriptorReport = "هیچ دستگاه یا مبدل USB/OTG متصلی شناسایی نشد."
                                            isStatusError = true
                                            statusMessage = usbDescriptorReport
                                        } else {
                                            val reportText = list.joinToString("\n\n") { dev ->
                                                NativeUsbCore.describeUsbDescriptors(dev)
                                            }
                                            usbDescriptorReport = reportText
                                            isStatusError = false
                                            statusMessage = "مشخصات سخت‌افزاری ${list.size} دستگاه USB خوانده شد ✅"
                                            addLog("USB Descriptors:\n$reportText")
                                        }
                                    },
                                    formatBytes = ::formatBytes
                                )
                            }

                            else -> {
                                SamsungZeroRootCscCard(
                                    s = s,
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    samAtReady = activeAtModem != null && !isBusy,
                                    canSwitchSamsungToAtModem = canSwitchSamsungToAtModemState,
                                    samAtInfo = samAtInfo,
                                    samCscCode = samCscInput,
                                    onSamCscCodeChange = { samCscInput = it.uppercase().take(3) },
                                    onSwitchToSamsungAtModem = onSwitchSamsungToAtModemAction,
                                    onReadSamAtInfo = onReadSamAtInfoAction,
                                    onChangeSamCsc = onChangeSamCscAction,
                                    onRebootSamAt = onRebootSamAtAction,
                                    hostPassiveReport = hostPassiveCscReport,
                                    shellCscReport = shellCscReport,
                                    shizukuReady = shizukuStatusState.isReady,
                                    adbOtgReady = activeAdb != null && !adbModeState.equals("sideload", ignoreCase = true),
                                    onInspectShellCsc = onInspectShellCscAction,
                                    onLaunchPreconfig = onLaunchPreconfigAction,
                                    onOpenDialerCode = { code -> openDialerCode(code) }
                                )
                            }
                            }
                        }
                    }

                    1 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(adbScrollStates[adbToolsSubTab.coerceIn(0, 3)]),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UsbConnectionCard(
                            s = s,
                            enhancedSpeed = enhancedSpeed,
                            onBrowseUsbFlash = { safFolderPicker.launch(null) }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0 to (if (currentLanguage.isRtl) "ADB و Fastboot" else "ADB & Fastboot"),
                                1 to (if (currentLanguage.isRtl) "مانیتور زنده و Logcat" else "Live Monitor & Logcat"),
                                2 to (if (currentLanguage.isRtl) "نصب APK و عیب‌یابی" else "Apps, Debloat & Diag"),
                                3 to (if (currentLanguage.isRtl) "PeerLink و ترمینال" else "PeerLink & Terminal")
                            ).forEach { (idx, label) ->
                                SubSectionButton(
                                    label = label,
                                    selected = adbToolsSubTab == idx,
                                    onClick = { adbToolsSubTab = idx },
                                    modifier = Modifier.width(138.dp)
                                )
                            }
                        }

                        KeepAliveInlineSwitch(
                            selectedKey = adbToolsSubTab.coerceIn(0, 3),
                            keys = listOf(0, 1, 2, 3),
                            modifier = Modifier.fillMaxWidth()
                        ) { aSubKey ->
                            when (aSubKey) {
                            0 -> AdbFastbootTab(
                                s = s,
                        adbMode = adbModeState,
                        adbCommand = adbCommand,
                        onAdbCommandChange = { adbCommand = it },
                        adbOutput = adbOutput,
                        onRunAdbShell = {
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            val cleanCmd = adbCommand.trim()
                            isBusy = true
                            scope.launch {
                                try {
                                    val rebootMatch = Regex("""^(?:adb\s+)?reboot(?:\s+([a-zA-Z0-9_-]+))?$""", RegexOption.IGNORE_CASE).matchEntire(cleanCmd)
                                    if (rebootMatch != null) {
                                        val target = rebootMatch.groupValues.getOrNull(1).orEmpty().trim()
                                        addLog("ADB reboot -> ${target.ifBlank { "system" }} (routed from shell)")
                                        withContext(Dispatchers.IO) { adb.reboot(target) }
                                        adbOutput = s.adbRebootSent(target.ifBlank { s.adbRestartBtn })
                                        isStatusError = false
                                        statusMessage = adbOutput
                                    } else {
                                        addLog("adb shell > $adbCommand")
                                        val res = withContext(Dispatchers.IO) { adb.shell(adbCommand) }
                                        adbOutput = res.ifBlank { s.adbEmptyOutput }
                                        addLog(adbOutput.take(240))
                                    }
                                } catch (e: Exception) {
                                    addLog("ADB Shell error: ${e.message}")
                                    adbOutput = e.message ?: "ADB Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onAdbReboot = { target ->
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            val targetLabel = target.ifBlank { s.adbRestartBtn }
                            isBusy = true
                            scope.launch {
                                try {
                                    addLog("ADB reboot -> ${target.ifBlank { "system" }}")
                                    withContext(Dispatchers.IO) { adb.reboot(target) }
                                    isStatusError = false
                                    statusMessage = s.adbRebootSent(targetLabel)
                                } catch (e: Exception) {
                                    addLog("ADB Reboot error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "ADB Reboot Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onAdbRebootSafeMode = {
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                try {
                                    val outcome = withContext(Dispatchers.IO) {
                                        adb.rebootToSafeMode { addLog(it) }
                                    }
                                    isStatusError = false
                                    statusMessage = if (outcome == "safemode_rebooted") {
                                        s.adbSafeModeSentMsg
                                    } else {
                                        s.adbSafeModeNonRootMsg
                                    }
                                } catch (e: Exception) {
                                    addLog("ADB Safe Mode error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Safe Mode Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        recoveryZipFile = recoveryZipFile,
                        onPickRecoveryZip = {
                            recoveryDirectZipPicker.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/vnd.android.package-archive",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        onClearRecoveryZip = {
                            recoveryZipFile = null
                            addLog("فایل ریکاوری کاستوم از انتخاب حذف شد.")
                        },
                        onDirectFlashRecoveryZip = {
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            val zipFile = recoveryZipFile ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                resetOperationCancellation()
                                progressFraction = 0f
                                progressLabel = "Custom Recovery Flash (${zipFile.name})"
                                FlashForegroundService.update(
                                    this@MainActivity,
                                    "Recovery Flash (${zipFile.name})",
                                    s.notifFlashKeepConnected,
                                    1
                                )
                                var lastPct = -1
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        adb.flashZipInCustomRecovery(
                                            resolver = contentResolver,
                                            uri = zipFile.uri,
                                            fileName = zipFile.name,
                                            fileSize = zipFile.size,
                                            onLog = { addLog(it) },
                                            onProgress = { sent, total ->
                                                val frac = if (total > 0L) sent.toFloat() / total.toFloat() else 0f
                                                val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                                if (pct != lastPct) {
                                                    lastPct = pct
                                                    FlashForegroundService.update(
                                                        this@MainActivity,
                                                        "Recovery Flash ($pct%)",
                                                        s.notifFlashKeepConnected,
                                                        pct
                                                    )
                                                }
                                                runOnUiThread {
                                                    if (!operationCancelled) {
                                                        progressFraction = frac.coerceIn(0f, 1f)
                                                        progressLabel = "${zipFile.name} (${formatBytes(sent)} / ${formatBytes(total)})"
                                                    }
                                                }
                                            },
                                            isCancelled = { operationCancelled }
                                        )
                                    }
                                    progressFraction = 1f
                                    isStatusError = false
                                    adbOutput = result.ifBlank { s.twrpFlashDone(zipFile.name) }
                                    statusMessage = s.twrpFlashDone(zipFile.name)
                                } catch (_: CancellationException) {
                                    addLog(s.operationCancelledMsg)
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = false
                                    statusMessage = s.operationCancelledMsg
                                } catch (e: Exception) {
                                    addLog("Recovery direct flash error: ${e.message}")
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = true
                                    statusMessage = e.message ?: "Recovery Flash Error"
                                } finally {
                                    FlashForegroundService.stop(this@MainActivity)
                                    resetOperationCancellation()
                                    isBusy = false
                                }
                            }
                        },
                        onStartTwrpSideload = {
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                try {
                                    val out = withContext(Dispatchers.IO) {
                                        adb.enterTwrpSideload { addLog(it) }
                                    }
                                    adbOutput = out
                                    isStatusError = false
                                } catch (e: Exception) {
                                    addLog("Recovery Sideload trigger error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Recovery Sideload Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onCancelTwrpSideload = {
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                try {
                                    val out = withContext(Dispatchers.IO) {
                                        adb.cancelSideloadWait { addLog(it) }
                                    }
                                    adbOutput = out
                                    isStatusError = false
                                    statusMessage = s.twrpCancelSideloadDone
                                } catch (e: Exception) {
                                    addLog("Cancel Sideload error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Cancel Sideload Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onWipeRecoveryCache = {
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                try {
                                    val out = withContext(Dispatchers.IO) {
                                        adb.wipeCacheInRecovery { addLog(it) }
                                    }
                                    adbOutput = out.ifBlank { s.twrpWipeCacheDone }
                                    isStatusError = false
                                    statusMessage = s.twrpWipeCacheDone
                                } catch (e: Exception) {
                                    addLog("Wipe Cache error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Wipe Cache Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        adbPushFile = adbPushFile,
                        adbPushRemotePath = adbPushRemotePath,
                        onAdbPushRemotePathChange = { adbPushRemotePath = it },
                        onPickAdbPushFile = { adbPushPicker.launch(arrayOf("*/*")) },
                        onClearAdbPushFile = {
                            adbPushFile = null
                            adbPushRemotePath = "/sdcard/Download/"
                            addLog("فایل ADB Push از انتخاب حذف شد.")
                        },
                        onSendAdbPush = {
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            val srcFile = adbPushFile ?: return@AdbFastbootTab
                            val remotePath = adbPushRemotePath.trim().ifBlank { "/sdcard/Download/${srcFile.name}" }
                            isBusy = true
                            scope.launch {
                                resetOperationCancellation()
                                progressFraction = 0f
                                progressLabel = "ADB Push (${srcFile.name})"
                                FlashForegroundService.update(
                                    this@MainActivity,
                                    "ADB Push (${srcFile.name})",
                                    s.notifFlashKeepConnected,
                                    1
                                )
                                var lastPct = -1
                                try {
                                    withContext(Dispatchers.IO) {
                                        adb.pushUri(
                                            resolver = contentResolver,
                                            uri = srcFile.uri,
                                            remotePath = remotePath,
                                            fileSize = srcFile.size,
                                            onLog = { addLog(it) },
                                            onProgress = { sent, total ->
                                                val frac = if (total > 0L) sent.toFloat() / total.toFloat() else 0f
                                                val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                                if (pct != lastPct) {
                                                    lastPct = pct
                                                    FlashForegroundService.update(
                                                        this@MainActivity,
                                                        "ADB Push ($pct%)",
                                                        s.notifFlashKeepConnected,
                                                        pct
                                                    )
                                                }
                                                runOnUiThread {
                                                    if (!operationCancelled) {
                                                        progressFraction = frac.coerceIn(0f, 1f)
                                                        progressLabel = "${srcFile.name} (${formatBytes(sent)} / ${formatBytes(total)})"
                                                    }
                                                }
                                            },
                                            isCancelled = { operationCancelled }
                                        )
                                    }
                                    progressFraction = 1f
                                    isStatusError = false
                                    statusMessage = s.adbPushDone(remotePath)
                                } catch (_: CancellationException) {
                                    addLog(s.operationCancelledMsg)
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = false
                                    statusMessage = s.operationCancelledMsg
                                } catch (e: Exception) {
                                    addLog("ADB Push error: ${e.message}")
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = true
                                    statusMessage = e.message ?: "ADB Push Error"
                                } finally {
                                    FlashForegroundService.stop(this@MainActivity)
                                    resetOperationCancellation()
                                    isBusy = false
                                }
                            }
                        },
                        onPickAndInstallApk = {
                            apkInstallPicker.launch(
                                arrayOf(
                                    "application/vnd.android.package-archive",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        recoveryRestoreFile = recoveryRestoreFile,
                        onBackupRecovery = {
                            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                            recoveryBackupCreateLauncher.launch("recovery-backup-$stamp.img")
                        },
                        onPickRecoveryRestoreFile = {
                            recoveryRestorePicker.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        onClearRecoveryRestoreFile = {
                            recoveryRestoreFile = null
                            addLog("فایل بازگردانی ریکاوری از انتخاب حذف شد.")
                        },
                        onRestoreRecovery = {
                            if (isBusy) return@AdbFastbootTab
                            val srcFile = recoveryRestoreFile ?: return@AdbFastbootTab
                            val adb = activeAdb
                            val fb = activeFastboot
                            if (adb == null && fb == null) return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                resetOperationCancellation()
                                progressFraction = 0f
                                progressLabel = "${s.recoveryRestoreStartBtn} (${srcFile.name})"
                                FlashForegroundService.update(
                                    this@MainActivity,
                                    "Recovery Restore (${srcFile.name})",
                                    s.notifFlashKeepConnected,
                                    1
                                )
                                var lastPct = -1
                                try {
                                    withContext(Dispatchers.IO) {
                                        if (adb != null && !adbModeState.equals("sideload", ignoreCase = true)) {
                                            adb.restoreRecoveryFromUri(
                                                resolver = contentResolver,
                                                uri = srcFile.uri,
                                                fileName = srcFile.name,
                                                fileSize = srcFile.size,
                                                onLog = { addLog(it) },
                                                onProgress = { sent, total ->
                                                    val frac = if (total > 0L) sent.toFloat() / total.toFloat() else 0f
                                                    val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                                    if (pct != lastPct) {
                                                        lastPct = pct
                                                        FlashForegroundService.update(
                                                            this@MainActivity,
                                                            "Recovery Restore ($pct%)",
                                                            s.notifFlashKeepConnected,
                                                            pct
                                                        )
                                                    }
                                                    runOnUiThread {
                                                        if (!operationCancelled) {
                                                            progressFraction = frac.coerceIn(0f, 1f)
                                                            progressLabel = "${srcFile.name} (${formatBytes(sent)} / ${formatBytes(total)})"
                                                        }
                                                    }
                                                },
                                                isCancelled = { operationCancelled }
                                            )
                                        } else if (fb != null) {
                                            fb.flashUri(
                                                resolver = contentResolver,
                                                partition = "recovery",
                                                uri = srcFile.uri,
                                                fileName = srcFile.name,
                                                fileSize = srcFile.size,
                                                onLog = { addLog(it) },
                                                onProgress = { sent, total ->
                                                    val frac = if (total > 0L) sent.toFloat() / total.toFloat() else 0f
                                                    val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                                    if (pct != lastPct) {
                                                        lastPct = pct
                                                        FlashForegroundService.update(
                                                            this@MainActivity,
                                                            "Fastboot Recovery ($pct%)",
                                                            s.notifFlashKeepConnected,
                                                            pct
                                                        )
                                                    }
                                                    runOnUiThread {
                                                        if (!operationCancelled) {
                                                            progressFraction = frac.coerceIn(0f, 1f)
                                                            progressLabel = "recovery (${formatBytes(sent)} / ${formatBytes(total)})"
                                                        }
                                                    }
                                                },
                                                isCancelled = { operationCancelled }
                                            )
                                        }
                                    }
                                    progressFraction = 1f
                                    isStatusError = false
                                    statusMessage = s.recoveryRestoreDoneMsg(srcFile.name)
                                } catch (_: CancellationException) {
                                    addLog(s.operationCancelledMsg)
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = false
                                    statusMessage = s.operationCancelledMsg
                                } catch (e: Exception) {
                                    addLog("Recovery restore error: ${e.message}")
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = true
                                    statusMessage = e.message ?: "Recovery Restore Error"
                                } finally {
                                    FlashForegroundService.stop(this@MainActivity)
                                    resetOperationCancellation()
                                    isBusy = false
                                }
                            }
                        },
                        fastbootFile = fastbootFile,
                        fastbootPartition = fastbootPartition,
                        fastbootInfo = fastbootInfo,
                        onFastbootPartitionChange = { fastbootPartition = it },
                        onPickFastbootFile = { fastbootPicker.launch(arrayOf("*/*")) },
                        onClearFastbootFile = {
                            fastbootFile = null
                            addLog("فایل ایمیج Fastboot از انتخاب حذف شد.")
                        },
                        onInspectFastbootVars = {
                            if (isBusy) return@AdbFastbootTab
                            val fb = activeFastboot ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                try {
                                    val info = withContext(Dispatchers.IO) { fb.inspectVariables { addLog(it) } }
                                    fastbootInfo = info
                                    isStatusError = false
                                    statusMessage = "Fastboot — ${info.product.ifBlank { "OK" }} (${info.currentSlot.ifBlank { "no-slot" }})"
                                } catch (e: Exception) {
                                    addLog("Fastboot inspect error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Fastboot Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onFastbootFlash = {
                            if (isBusy) return@AdbFastbootTab
                            val fb = activeFastboot ?: return@AdbFastbootTab
                            val file = fastbootFile ?: return@AdbFastbootTab
                            val part = fastbootPartition.trim().ifBlank { "boot" }
                            isBusy = true
                            scope.launch {
                                resetOperationCancellation()
                                progressFraction = 0f
                                progressLabel = s.notifFastbootTitle(part)
                                FlashForegroundService.update(
                                    this@MainActivity,
                                    s.notifFastbootTitle(part),
                                    s.notifFlashKeepConnected,
                                    1
                                )
                                var lastPct = -1
                                try {
                                    withContext(Dispatchers.IO) {
                                        fb.flashUri(
                                            resolver = contentResolver,
                                            partition = part,
                                            uri = file.uri,
                                            fileName = file.name,
                                            fileSize = file.size,
                                            onLog = { addLog(it) },
                                            onProgress = { sent, total ->
                                                val frac = if (total > 0L) sent.toFloat() / total.toFloat() else 0f
                                                val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                                if (pct != lastPct) {
                                                    lastPct = pct
                                                    FlashForegroundService.update(
                                                        this@MainActivity,
                                                        "${s.notifFastbootTitle(part)} ($pct%)",
                                                        s.notifFlashKeepConnected,
                                                        pct
                                                    )
                                                }
                                                runOnUiThread {
                                                    if (!operationCancelled) {
                                                        progressFraction = frac.coerceIn(0f, 1f)
                                                        progressLabel = "$part (${formatBytes(sent)} / ${formatBytes(total)})"
                                                    }
                                                }
                                            },
                                            isCancelled = { operationCancelled }
                                        )
                                    }
                                    progressFraction = 1f
                                    isStatusError = false
                                    statusMessage = s.fastbootFlashDone(part)
                                } catch (_: CancellationException) {
                                    addLog(s.operationCancelledMsg)
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = false
                                    statusMessage = s.operationCancelledMsg
                                } catch (e: Exception) {
                                    addLog("Fastboot error: ${e.message}")
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = true
                                    statusMessage = e.message ?: "Fastboot Error"
                                } finally {
                                    FlashForegroundService.stop(this@MainActivity)
                                    resetOperationCancellation()
                                    isBusy = false
                                }
                            }
                        },
                        onFastbootCommand = { cmd ->
                            if (isBusy) return@AdbFastbootTab
                            val fb = activeFastboot ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                try {
                                    val r = withContext(Dispatchers.IO) {
                                        fb.smartExecuteBootloaderCommand(cmd) { addLog(it) }
                                    }
                                    isStatusError = r.status == "FAIL"
                                    statusMessage = "${r.status}: ${r.message.ifBlank { cmd }}"
                                } catch (e: Exception) {
                                    addLog("Fastboot command error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Fastboot Command Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onFastbootEnterEdl = {
                            if (isBusy) return@AdbFastbootTab
                            val fb = activeFastboot ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) { fb.enterEdl { addLog(it) } }
                                    isStatusError = false
                                    statusMessage = s.adbRebootSent("EDL (9008)")
                                } catch (e: Exception) {
                                    addLog("Fastboot EDL error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Fastboot EDL Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        onFastbootEnterMtkPreloader = {
                            if (isBusy) return@AdbFastbootTab
                            val fb = activeFastboot ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        addLog("Fastboot -> MTK Preloader (oem reboot-preloader)...")
                                        val r1 = fb.sendCommand("oem reboot-preloader")
                                        addLog("${r1.status}: ${r1.message}")
                                        if (r1.status != "OKAY") {
                                            val r2 = fb.sendCommand("reboot-preloader")
                                            addLog("Fallback reboot-preloader -> ${r2.status}: ${r2.message}")
                                            if (r2.status != "OKAY") {
                                                throw IllegalStateException(
                                                    r2.message.ifBlank { r1.message.ifBlank { "Fastboot preloader reboot rejected by bootloader." } }
                                                )
                                            }
                                        }
                                    }
                                    isStatusError = false
                                    statusMessage = s.adbRebootSent("MTK Preloader")
                                } catch (e: Exception) {
                                    addLog("Fastboot MTK Preloader error: ${e.message}")
                                    isStatusError = true
                                    statusMessage = e.message ?: "Fastboot MTK Preloader Error"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        samCscCode = samCscInput,
                        onSamCscCodeChange = { samCscInput = it.uppercase().take(3) },
                        samAtInfo = samAtInfo,
                        canSwitchSamsungToAtModem = canSwitchSamsungToAtModemState,
                        onSwitchToSamsungAtModem = onSwitchSamsungToAtModemAction,
                        onReadSamAtInfo = onReadSamAtInfoAction,
                        onChangeSamCsc = onChangeSamCscAction,
                        onRebootSamAt = onRebootSamAtAction,
                        hostPassiveCscReport = hostPassiveCscReport,
                        shellCscReport = shellCscReport,
                        shizukuReady = shizukuStatusState.isReady,
                        onInspectShellCsc = onInspectShellCscAction,
                        onLaunchPreconfig = onLaunchPreconfigAction,
                        onOpenDialerCode = { code -> openDialerCode(code) },
                        sideloadZipFile = sideloadZipFile,
                        onSyncRecoveryZipToSideload = { synced ->
                            sideloadZipFile = synced
                            addLog(s.sideloadAutoSyncedNote(synced.name))
                        },
                        onDownloadMagisk = {
                            addLog("Opening official Magisk GitHub Releases...")
                            openExternalUrl(MAGISK_RELEASES_URL)
                        },
                        onConvertMagiskApkToZip = {
                            apkToZipSourcePicker.launch(
                                arrayOf(
                                    "application/vnd.android.package-archive",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        onPickSideloadZip = {
                            sideloadZipPicker.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/vnd.android.package-archive",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        onClearSideloadZip = {
                            sideloadZipFile = null
                            addLog("فایل Sideload از انتخاب حذف شد.")
                        },
                        onStartSideload = {
                            if (isBusy) return@AdbFastbootTab
                            val adb = activeAdb ?: return@AdbFastbootTab
                            val zipFile = sideloadZipFile ?: return@AdbFastbootTab
                            isBusy = true
                            scope.launch {
                                resetOperationCancellation()
                                progressFraction = 0f
                                progressLabel = "ADB Sideload (${zipFile.name})"
                                FlashForegroundService.update(
                                    this@MainActivity,
                                    "ADB Sideload (${zipFile.name})",
                                    s.notifFlashKeepConnected,
                                    1
                                )
                                var lastPct = -1
                                try {
                                    withContext(Dispatchers.IO) {
                                        adb.sideloadUri(
                                            resolver = contentResolver,
                                            uri = zipFile.uri,
                                            fileName = zipFile.name,
                                            fileSize = zipFile.size,
                                            onLog = { addLog(it) },
                                            onProgress = { sent, total ->
                                                val frac = if (total > 0L) sent.toFloat() / total.toFloat() else 0f
                                                val pct = (frac * 100f).toInt().coerceIn(0, 100)
                                                if (pct != lastPct) {
                                                    lastPct = pct
                                                    FlashForegroundService.update(
                                                        this@MainActivity,
                                                        "ADB Sideload ($pct%)",
                                                        s.notifFlashKeepConnected,
                                                        pct
                                                    )
                                                }
                                                runOnUiThread {
                                                    if (!operationCancelled) {
                                                        progressFraction = frac.coerceIn(0f, 1f)
                                                        progressLabel = "${zipFile.name} (${formatBytes(sent)} / ${formatBytes(total)})"
                                                    }
                                                }
                                            },
                                            isCancelled = { operationCancelled }
                                        )
                                    }
                                    progressFraction = 1f
                                    isStatusError = false
                                    statusMessage = s.sideloadDoneMsg
                                } catch (_: CancellationException) {
                                    addLog(s.operationCancelledMsg)
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = false
                                    statusMessage = s.operationCancelledMsg
                                } catch (e: Exception) {
                                    addLog("ADB Sideload error: ${e.message}")
                                    progressFraction = 0f
                                    progressLabel = ""
                                    isStatusError = true
                                    statusMessage = e.message ?: "ADB Sideload Error"
                                } finally {
                                    FlashForegroundService.stop(this@MainActivity)
                                    resetOperationCancellation()
                            isBusy = false
                                }
                            }
                        }
                    )

                            1 -> {
                                OtgLiveMonitorAndEcosystemSection(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    targetAdbReady = activeAdb != null,
                                    screenshotBytes = otgScreenshotBytes,
                                    targetTelemetryText = otgTelemetryText,
                                    onCaptureScreenAndTelemetry = {
                                        val adb = activeAdb
                                        if (adb != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val (png, telem) = withContext(Dispatchers.IO) {
                                                        val cap = adb.captureScreenshotPng { addLog(it) }
                                                        val info = runCatching { adb.readLiveTargetTelemetry() }.getOrDefault("")
                                                        cap to info
                                                    }
                                                    otgScreenshotBytes = png
                                                    otgTelemetryText = telem
                                                    isStatusError = false
                                                    statusMessage = "اسکرین‌شات زنده صفحه گوشی مقصد گرفته شد ✅"
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Screenshot Error"
                                                    addLog("Screenshot Error: ${e.message}")
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onSaveScreenshotToPictures = {
                                        val png = otgScreenshotBytes
                                        if (png != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val savedPath = withContext(Dispatchers.IO) {
                                                        MultiAppToolboxEngine.saveScreenshotPng(this@MainActivity, png)
                                                    }
                                                    isStatusError = false
                                                    statusMessage = "تصویر در $savedPath ذخیره شد ✅"
                                                    addLog("Screenshot Saved ✅: $savedPath")
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Save Screenshot Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onSendRemoteInput = { inputArgs ->
                                        val adb = activeAdb
                                        if (adb != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val out = withContext(Dispatchers.IO) {
                                                        adb.sendRemoteInput(inputArgs)
                                                    }
                                                    isStatusError = false
                                                    statusMessage = out
                                                    addLog("Remote Input [$inputArgs]: $out")
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Remote Input Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    logcatText = otgLogcatText,
                                    logcatPriority = otgLogcatPriority,
                                    onLogcatPriorityChange = { otgLogcatPriority = it },
                                    logcatFilter = otgLogcatFilter,
                                    onLogcatFilterChange = { otgLogcatFilter = it },
                                    onRefreshLogcat = {
                                        val adb = activeAdb
                                        if (adb != null) {
                                            val prio = otgLogcatPriority
                                            val flt = otgLogcatFilter
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val txt = withContext(Dispatchers.IO) {
                                                        adb.readLogcatSnapshot(minPriority = prio, tagOrKeywordFilter = flt)
                                                    }
                                                    otgLogcatText = txt
                                                    isStatusError = false
                                                    statusMessage = "لاگ زنده Logcat (*:$prio) خوانده شد ✅"
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Logcat Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onClearLogcat = {
                                        val adb = activeAdb
                                        if (adb != null) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val res = withContext(Dispatchers.IO) { adb.clearLogcat() }
                                                    otgLogcatText = ""
                                                    isStatusError = false
                                                    statusMessage = res
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Clear Logcat Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onExportLogcat = {
                                        val txt = otgLogcatText
                                        if (txt.isNotBlank()) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val path = withContext(Dispatchers.IO) {
                                                        MultiAppToolboxEngine.saveLogcatText(this@MainActivity, txt)
                                                    }
                                                    isStatusError = false
                                                    statusMessage = "فایل Logcat در $path ذخیره شد ✅"
                                                    addLog("Logcat Exported ✅: $path")
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Export Logcat Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    }
                                )
                            }

                            2 -> {
                                ProTargetScopeCard(
                                    isFa = currentLanguage.isRtl,
                                    onTargetOtg = proTargetOtg,
                                    onTargetOtgChange = { proTargetOtg = it }
                                )
                                SplitApkAndDebloaterCard(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    debloatPackages = debloatPackages,
                                    onInstallSplitBundle = { splitApkBundlePicker.launch(arrayOf("*/*")) },
                                    onScanPackages = { includeSys, query ->
                                        scope.launch {
                                            isBusy = true
                                            try {
                                                val list = withContext(Dispatchers.IO) {
                                                    AppManagerAndKnoxEngine.listPackagesForDebloat(
                                                        context = this@MainActivity,
                                                        onTargetOtg = proTargetOtg,
                                                        includeSystem = includeSys,
                                                        filterText = query,
                                                        rootGranted = rootStatusState.isGranted,
                                                        activeAdb = activeAdb
                                                    )
                                                }
                                                debloatPackages = list
                                                isStatusError = false
                                                statusMessage = "${list.size} پکیج بارگذاری شد ✅"
                                            } catch (e: Exception) {
                                                isStatusError = true
                                                statusMessage = e.message ?: "Package Scan Error"
                                            } finally {
                                                isBusy = false
                                            }
                                        }
                                    },
                                    onDebloatPackage = { pkgName ->
                                        scope.launch {
                                            isBusy = true
                                            try {
                                                val msg = withContext(Dispatchers.IO) {
                                                    AppManagerAndKnoxEngine.debloatPackageSafe(
                                                        context = this@MainActivity,
                                                        onTargetOtg = proTargetOtg,
                                                        packageName = pkgName,
                                                        rootGranted = rootStatusState.isGranted,
                                                        activeAdb = activeAdb,
                                                        onLog = { addLog(it) }
                                                    )
                                                }
                                                debloatPackages = debloatPackages.map {
                                                    if (it.packageName == pkgName) it.copy(disabled = true) else it
                                                }
                                                isStatusError = false
                                                statusMessage = msg
                                            } catch (e: Exception) {
                                                isStatusError = true
                                                statusMessage = e.message ?: "Debloat Error"
                                            } finally {
                                                isBusy = false
                                            }
                                        }
                                    },
                                    onRestorePackage = { pkgName ->
                                        scope.launch {
                                            isBusy = true
                                            try {
                                                val msg = withContext(Dispatchers.IO) {
                                                    AppManagerAndKnoxEngine.restoreDebloatedPackage(
                                                        context = this@MainActivity,
                                                        onTargetOtg = proTargetOtg,
                                                        packageName = pkgName,
                                                        rootGranted = rootStatusState.isGranted,
                                                        activeAdb = activeAdb,
                                                        onLog = { addLog(it) }
                                                    )
                                                }
                                                debloatPackages = debloatPackages.map {
                                                    if (it.packageName == pkgName) it.copy(disabled = false) else it
                                                }
                                                isStatusError = false
                                                statusMessage = msg
                                            } catch (e: Exception) {
                                                isStatusError = true
                                                statusMessage = e.message ?: "Restore Error"
                                            } finally {
                                                isBusy = false
                                            }
                                        }
                                    }
                                )
                                ShopDiagnosticsCard(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    shopDiagReport = shopDiagReport,
                                    onRunShopDiagnostics = {
                                        scope.launch {
                                            isBusy = true
                                            try {
                                                val report = withContext(Dispatchers.IO) {
                                                    DiagnosticsAndMacrosEngine.runShopHardwareDiagnostics(
                                                        context = this@MainActivity,
                                                        onTargetOtg = proTargetOtg,
                                                        rootGranted = rootStatusState.isGranted,
                                                        activeAdb = activeAdb,
                                                        onLog = { addLog(it) }
                                                    )
                                                }
                                                shopDiagReport = report
                                                isStatusError = false
                                                statusMessage = "گزارش جامع سلامت سخت‌افزار آماده شد ✅"
                                            } catch (e: Exception) {
                                                isStatusError = true
                                                statusMessage = e.message ?: "Diagnostics Error"
                                            } finally {
                                                isBusy = false
                                            }
                                        }
                                    }
                                )
                            }

                            else -> {
                                PeerLinkSection(
                                    isFa = currentLanguage.isRtl,
                                    isBusy = isBusy,
                                    operationMode = peerOperationMode,
                                    onOperationModeChange = { nextMode ->
                                        peerOperationMode = nextMode
                                        peerLocalIpList = PeerLinkEngine.getLocalIpv4Addresses()
                                        if (nextMode != AppOperationMode.TARGET_LISTENER && peerListenerActive) {
                                            runCatching { peerLinkServerRef?.stop() }
                                            peerLinkServerRef = null
                                            peerListenerActive = false
                                        }
                                    },
                                    targetAdbReady = activeAdb != null,
                                    listenerActive = peerListenerActive,
                                    listenerPort = PeerLinkEngine.DEFAULT_TCP_PORT,
                                    listenerPin = peerListenerPin,
                                    localIpList = peerLocalIpList,
                                    allowRemoteControl = peerAllowRemoteControl,
                                    onAllowRemoteControlChange = { peerAllowRemoteControl = it },
                                    onRegeneratePin = { peerListenerPin = PeerLinkEngine.generateDefaultPin() },
                                    onToggleListener = {
                                        if (peerListenerActive) {
                                            runCatching { peerLinkServerRef?.stop() }
                                            peerLinkServerRef = null
                                            peerListenerActive = false
                                            isStatusError = false
                                            statusMessage = "سرور PeerLink متوقف شد."
                                        } else {
                                            peerLocalIpList = PeerLinkEngine.getLocalIpv4Addresses()
                                            val srv = PeerLinkEngine.PeerLinkServer(
                                                context = this@MainActivity,
                                                appVersion = APP_VERSION_LABEL,
                                                port = PeerLinkEngine.DEFAULT_TCP_PORT,
                                                pinProvider = { peerListenerPin },
                                                allowRemoteControlProvider = { peerAllowRemoteControl },
                                                rootGrantedProvider = { rootStatusState.isGranted },
                                                shizukuReadyProvider = { shizukuStatusState.isReady },
                                                onLog = { addLog(it) },
                                                onFileReceived = { rf ->
                                                    runOnUiThread {
                                                        peerReceivedFiles.add(0, rf)
                                                        val qType = RootEngine.classifyQueueFile(rf.fileName)
                                                        val libCat = when {
                                                            rf.fileName.endsWith(".img", ignoreCase = true) -> LibraryArtifactCategory.RECOVERY
                                                            rf.fileName.contains("magisk", ignoreCase = true) -> LibraryArtifactCategory.ROOT_MAGISK
                                                            else -> LibraryArtifactCategory.CUSTOM_ROM
                                                        }
                                                        val newLibItem = DownloadedLibraryItem(
                                                            id = rf.id,
                                                            fileName = rf.fileName,
                                                            uriString = rf.uriString,
                                                            savedPathLabel = rf.savedPathLabel,
                                                            sizeBytes = rf.sizeBytes,
                                                            sha256 = rf.sha256,
                                                            category = libCat,
                                                            codename = rf.codename,
                                                            downloadedAtMs = rf.receivedAtMs
                                                        )
                                                        val updatedLib = listOf(newLibItem) + downloadedLibraryItems.filterNot { it.id == rf.id }
                                                        downloadedLibraryItems = updatedLib
                                                        FirmwareLibraryEngine.saveDownloadedItems(this@MainActivity, updatedLib)
                                                        if (rf.autoQueued) {
                                                            queueItems.add(
                                                                MultiFlashQueueItem(
                                                                    id = "peerq_${rf.receivedAtMs}_${rf.fileName}",
                                                                    uri = Uri.parse(rf.uriString),
                                                                    name = rf.fileName,
                                                                    size = rf.sizeBytes,
                                                                    type = qType,
                                                                    enabled = true
                                                                )
                                                            )
                                                        }
                                                        isStatusError = false
                                                        statusMessage = "${rf.fileName} از گوشی مقابل دریافت و به صف اضافه شد ✅"
                                                    }
                                                },
                                                onRemoteCommand = { cmdDesc ->
                                                    runOnUiThread { addLog("Peer Remote: $cmdDesc") }
                                                }
                                            )
                                            try {
                                                srv.start()
                                                peerLinkServerRef = srv
                                                peerListenerActive = true
                                                isStatusError = false
                                                statusMessage = "سرور PeerLink روشن شد (PIN: $peerListenerPin) ✅"
                                            } catch (e: Exception) {
                                                isStatusError = true
                                                statusMessage = e.message ?: "Peer Server Start Error"
                                            }
                                        }
                                    },
                                    receivedFiles = peerReceivedFiles,
                                    onOpenQueueTab = {
                                        selectedTab = 2
                                        rootToolkitSubTab = 0
                                    },
                                    discoveredPeers = peerDiscoveredPeers,
                                    isScanningPeers = peerIsScanning,
                                    onScanPeers = {
                                        if (!peerIsScanning) {
                                            peerIsScanning = true
                                            scope.launch {
                                                try {
                                                    val found = withContext(Dispatchers.IO) {
                                                        PeerLinkEngine.discoverPeersOnLan(2500)
                                                    }
                                                    peerDiscoveredPeers = found
                                                    isStatusError = false
                                                    statusMessage = if (found.isEmpty()) {
                                                        "دستگاهی با PeerLink روشن در این شبکه یافت نشد."
                                                    } else {
                                                        "${found.size} گوشی متصل با OTG FlashTool پیدا شد ✅"
                                                    }
                                                } finally {
                                                    peerIsScanning = false
                                                }
                                            }
                                        }
                                    },
                                    peerHostInput = peerHostInput,
                                    onPeerHostInputChange = { peerHostInput = it },
                                    peerPortInput = peerPortInput,
                                    onPeerPortInputChange = { peerPortInput = it },
                                    peerPinInput = peerPinInput,
                                    onPeerPinInputChange = { peerPinInput = it },
                                    connectedPeerInfo = peerConnectedInfo,
                                    onConnectPeer = {
                                        val host = peerHostInput.trim()
                                        val port = peerPortInput.trim().toIntOrNull() ?: PeerLinkEngine.DEFAULT_TCP_PORT
                                        val pin = peerPinInput.trim()
                                        if (host.isNotEmpty()) {
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val info = withContext(Dispatchers.IO) {
                                                        PeerLinkEngine.connectAndFetchPeerInfo(host, port, pin)
                                                    }
                                                    peerConnectedInfo = info
                                                    isStatusError = false
                                                    statusMessage = "متصل شد به ${info.brand} ${info.model} (${info.codename}) ✅"
                                                    addLog("PeerLink Paired ✅: ${info.brand} ${info.model} (${info.codename})")
                                                } catch (e: Exception) {
                                                    peerConnectedInfo = null
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Peer Connect Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onDisconnectPeer = {
                                        peerConnectedInfo = null
                                        peerShellOutput = ""
                                    },
                                    onLoadPeerCodenameInLibrary = { info ->
                                        val peerProfile = DeviceSpecProfile(
                                            source = com.otgflashtool.app.tools.DeviceProfileSource.USB_TARGET,
                                            brand = info.brand,
                                            model = info.model,
                                            codename = info.codename,
                                            socOrBoard = "PeerLink (${info.abiLabel})",
                                            is64Bit = info.is64Bit,
                                            ramGb = 6f,
                                            androidSdk = info.sdkInt,
                                            isAb = info.isAb,
                                            trebleSupported = info.sdkInt >= 26,
                                            partitionLayoutHint = if (info.isAb) "A/B (PeerLink)" else "A-only (PeerLink)"
                                        )
                                        selectedTab = 0
                                        flashSubTab = 3
                                        if (!isFetchingLibrary) {
                                            isFetchingLibrary = true
                                            scope.launch {
                                                try {
                                                    val items = withContext(Dispatchers.IO) {
                                                        FirmwareLibraryEngine.fetchLibraryDownloads(peerProfile) { addLog(it) }
                                                    }
                                                    libraryArtifacts = items
                                                    isStatusError = false
                                                    statusMessage = "کتابخانه [${info.codename}]: ${items.size} فایل یافت شد ✅"
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Library Fetch Error"
                                                } finally {
                                                    isFetchingLibrary = false
                                                }
                                            }
                                        }
                                    },
                                    enabledQueueCount = queueItems.count { it.enabled },
                                    onPickAndSendFileToPeer = {
                                        if (peerConnectedInfo == null) {
                                            isStatusError = true
                                            statusMessage = "ابتدا به گوشی دوم متصل شوید."
                                        } else {
                                            peerFileBeamPicker.launch(arrayOf("*/*"))
                                        }
                                    },
                                    onSendEnabledQueueToPeer = {
                                        val peer = peerConnectedInfo
                                        val enabled = queueItems.filter { it.enabled }
                                        if (peer != null && enabled.isNotEmpty()) {
                                            val targetHost = peerHostInput.trim().ifBlank { peer.hostIp }
                                            val targetPort = peerPortInput.trim().toIntOrNull() ?: PeerLinkEngine.DEFAULT_TCP_PORT
                                            val targetPin = peerPinInput.trim()
                                            scope.launch {
                                                isBusy = true
                                                progressFraction = 0.02f
                                                progressLabel = "ارسال صف (${enabled.size} فایل)..."
                                                try {
                                                    withContext(Dispatchers.IO) {
                                                        for ((idx, item) in enabled.withIndex()) {
                                                            PeerLinkEngine.pushFileToPeer(
                                                                context = this@MainActivity,
                                                                host = targetHost,
                                                                port = targetPort,
                                                                pin = targetPin,
                                                                uri = item.uri,
                                                                fileName = item.name,
                                                                fileSize = item.size,
                                                                codename = peer.codename,
                                                                autoAddQueue = true,
                                                                onProgress = { sent, tot ->
                                                                    val stepFrac = if (tot > 0L) sent.toFloat() / tot.toFloat() else 0f
                                                                    val overall = ((idx.toFloat() + stepFrac) / enabled.size.toFloat()).coerceIn(0.01f, 1f)
                                                                    runOnUiThread {
                                                                        progressFraction = overall
                                                                        progressLabel = "[${idx + 1}/${enabled.size}] ${item.name}"
                                                                    }
                                                                }
                                                            )
                                                            addLog("Peer Queue [${idx + 1}/${enabled.size}] ✅: ${item.name}")
                                                        }
                                                    }
                                                    progressFraction = 1f
                                                    isStatusError = false
                                                    statusMessage = "تمام ${enabled.size} فایل صف به گوشی مقابل منتقل شد ✅"
                                                } catch (e: Exception) {
                                                    addLog("Peer Queue Beam Error: ${e.message}")
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Peer Queue Error"
                                                } finally {
                                                    progressFraction = 0f
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onSendRemoteRebootToPeer = { rTarget ->
                                        val peer = peerConnectedInfo
                                        if (peer != null) {
                                            val targetHost = peerHostInput.trim().ifBlank { peer.hostIp }
                                            val targetPort = peerPortInput.trim().toIntOrNull() ?: PeerLinkEngine.DEFAULT_TCP_PORT
                                            val targetPin = peerPinInput.trim()
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val msg = withContext(Dispatchers.IO) {
                                                        PeerLinkEngine.sendRemoteReboot(targetHost, targetPort, targetPin, rTarget)
                                                    }
                                                    isStatusError = false
                                                    statusMessage = msg
                                                    addLog("Peer Remote Reboot: $msg")
                                                } catch (e: Exception) {
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Peer Remote Reboot Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    peerShellOutput = peerShellOutput,
                                    onSendRemoteShellToPeer = { cmd ->
                                        val peer = peerConnectedInfo
                                        if (peer != null) {
                                            val targetHost = peerHostInput.trim().ifBlank { peer.hostIp }
                                            val targetPort = peerPortInput.trim().toIntOrNull() ?: PeerLinkEngine.DEFAULT_TCP_PORT
                                            val targetPin = peerPinInput.trim()
                                            scope.launch {
                                                isBusy = true
                                                try {
                                                    val out = withContext(Dispatchers.IO) {
                                                        PeerLinkEngine.sendRemoteShell(targetHost, targetPort, targetPin, cmd)
                                                    }
                                                    peerShellOutput = out
                                                    isStatusError = false
                                                    addLog("Peer Shell [$cmd]:\n$out")
                                                } catch (e: Exception) {
                                                    peerShellOutput = e.message ?: "Error"
                                                    isStatusError = true
                                                    statusMessage = e.message ?: "Peer Shell Error"
                                                } finally {
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    onExportSelfApk = {
                                        scope.launch {
                                            isBusy = true
                                            try {
                                                val exported = withContext(Dispatchers.IO) {
                                                    PeerLinkEngine.exportSelfApkToDownloads(this@MainActivity, APP_VERSION_LABEL)
                                                }
                                                isStatusError = false
                                                statusMessage = "APK در ${exported.second} ذخیره شد؛ به گوشی دوم بفرستید و نصب کنید ✅"
                                                addLog("Self APK Exported ✅: ${exported.second}")
                                            } catch (e: Exception) {
                                                isStatusError = true
                                                statusMessage = e.message ?: "Export APK Error"
                                            } finally {
                                                isBusy = false
                                            }
                                        }
                                    },
                                    onInstallSelfViaOtgAdb = {
                                        val adb = activeAdb
                                        if (adb != null) {
                                            val srcApkFile = File(applicationInfo.sourceDir)
                                            if (!srcApkFile.exists()) {
                                                isStatusError = true
                                                statusMessage = "فایل APK برنامه در دسترس نیست."
                                            } else {
                                                scope.launch {
                                                    isBusy = true
                                                    progressFraction = 0.1f
                                                    progressLabel = "نصب OTG FlashTool روی گوشی دوم..."
                                                    try {
                                                        val res = withContext(Dispatchers.IO) {
                                                            adb.installApk(
                                                                resolver = contentResolver,
                                                                uri = Uri.fromFile(srcApkFile),
                                                                fileName = "OTGFlashTool-$APP_VERSION_LABEL.apk",
                                                                fileSize = srcApkFile.length(),
                                                                onLog = { addLog(it) },
                                                                onProgress = { sent, tot ->
                                                                    val frac = if (tot > 0L) (sent.toFloat() / tot.toFloat()).coerceIn(0.05f, 1f) else 0.5f
                                                                    runOnUiThread { progressFraction = frac }
                                                                }
                                                            )
                                                        }
                                                        progressFraction = 1f
                                                        isStatusError = false
                                                        statusMessage = "نصب روی گوشی دوم: ${res.trim()} ✅"
                                                    } catch (e: Exception) {
                                                        isStatusError = true
                                                        statusMessage = e.message ?: "OTG APK Install Error"
                                                    } finally {
                                                        progressFraction = 0f
                                                        isBusy = false
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    formatBytes = ::formatBytes
                                )

                                TerminalEmulatorSection(
                                    isFa = currentLanguage.isRtl,
                                    sessions = terminalSessions.toList(),
                                    activeSessionId = activeTerminalSessionId,
                                    targetAdbReady = activeAdb != null,
                                    hasHostRoot = rootStatusState.isGranted || shizukuStatusState.isRootMode,
                                    shizukuReady = shizukuStatusState.isReady,
                                    macros = terminalMacros,
                                    onSelectSession = { activeTerminalSessionId = it },
                                    onCreateSession = {
                                        terminalSeqCounter += 1
                                        val newId = "sess_$terminalSeqCounter"
                                        terminalSessions.add(
                                            TerminalSessionState(
                                                id = newId,
                                                title = "Term $terminalSeqCounter",
                                                mode = TerminalTransportMode.HOST_SHELL,
                                                cwd = TerminalEmulatorEngine.defaultCwd(this@MainActivity),
                                                lines = TerminalEmulatorEngine.initialBannerLines(this@MainActivity, currentLanguage.isRtl)
                                            )
                                        )
                                        activeTerminalSessionId = newId
                                    },
                                    onCloseSession = { sid ->
                                        if (terminalSessions.size > 1) {
                                            TerminalEmulatorEngine.cancelSession(sid)
                                            terminalSessions.removeAll { it.id == sid }
                                            if (activeTerminalSessionId == sid && terminalSessions.isNotEmpty()) {
                                                activeTerminalSessionId = terminalSessions.last().id
                                            }
                                        }
                                    },
                                    onChangeSessionMode = { sid, newMode ->
                                        val idx = terminalSessions.indexOfFirst { it.id == sid }
                                        if (idx >= 0) {
                                            val s0 = terminalSessions[idx]
                                            val defaultDir = if (newMode == TerminalTransportMode.TARGET_ADB_OTG) "/" else TerminalEmulatorEngine.defaultCwd(this@MainActivity)
                                            terminalSessions[idx] = s0.copy(mode = newMode, cwd = defaultDir)
                                        }
                                    },
                                    onRunCommand = { sid, cmd ->
                                        runTerminalCmdInSession(sid, cmd, forcedMode = null)
                                    },
                                    onClearSession = { sid ->
                                        val idx = terminalSessions.indexOfFirst { it.id == sid }
                                        if (idx >= 0) {
                                            terminalSessions[idx] = terminalSessions[idx].copy(
                                                lines = TerminalEmulatorEngine.initialBannerLines(this@MainActivity, currentLanguage.isRtl)
                                            )
                                        }
                                    },
                                    onCancelSession = { sid ->
                                        TerminalEmulatorEngine.cancelSession(sid)
                                        val idx = terminalSessions.indexOfFirst { it.id == sid }
                                        if (idx >= 0) {
                                            val cur = terminalSessions[idx]
                                            terminalSessions[idx] = cur.copy(
                                                isRunning = false,
                                                lines = (cur.lines + TerminalLine("^C (Interrupted)", TerminalLineKind.STDERR)).takeLast(500)
                                            )
                                        }
                                    },
                                    onRunMacro = { sid, macro ->
                                        runTerminalCmdInSession(sid, macro.command, forcedMode = macro.mode)
                                    },
                                    onSaveMacro = { name, cmd, mode ->
                                        val next = terminalMacros + TerminalMacro(
                                            id = "m_${System.currentTimeMillis()}",
                                            name = name,
                                            command = cmd,
                                            mode = mode
                                        )
                                        terminalMacros = next
                                        DiagnosticsAndMacrosEngine.saveMacros(this@MainActivity, next)
                                        isStatusError = false
                                        statusMessage = "ماکرو «$name» ذخیره شد ✅"
                                    },
                                    onDeleteMacro = { macroId ->
                                        val next = terminalMacros.filterNot { it.id == macroId }
                                        terminalMacros = next
                                        DiagnosticsAndMacrosEngine.saveMacros(this@MainActivity, next)
                                    }
                                )
                            }
                            }
                        }
                    }

                    2 -> {
                        val targetLabel = when {
                            activeAdb != null -> "ADB (${adbModeState.ifBlank { activeAdb?.adbMode.orEmpty() }})"
                            activeFastboot != null -> "Fastboot (${fastbootInfo?.product?.ifBlank { "ready" } ?: "ready"})"
                            activeDownloadMode != null -> "Download Mode (Loke)"
                            else -> if (currentLanguage.isRtl) "متصل نیست" else "Not Connected"
                        }
                        val useShizukuRoot = !rootStatusState.isGranted && shizukuStatusState.isRootMode
                        val effectiveActiveSlot = rootStatusState.activeSlot.ifBlank { shizukuStatusState.activeSlot }
                        RootAndToolkitTab(
                            appLang = currentLanguage,
                            isBusy = isBusy,
                            rootStatus = rootStatusState,
                            onToggleRootOptIn = { toggleRootOptIn(it) },
                            onProbeRootNow = { probeRootAccessAsync() },
                            onResetHostUsbWithRoot = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        withContext(Dispatchers.IO) {
                                            RootEngine.resetHostUsbOtgWithRoot(
                                                onLog = { addLog(it) },
                                                context = this@MainActivity,
                                                useShizukuRoot = useShizukuRoot
                                            )
                                        }
                                        refreshUsbDevices()
                                        isStatusError = false
                                        statusMessage = "دسترسی پورت USB OTG با روت/Shizuku بازنشانی شد ✅"
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Root USB Reset Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onBackupHostPartitions = {
                                scope.launch {
                                    isBusy = true
                                    progressFraction = 0.25f
                                    progressLabel = "بکاپ روت Boot / Recovery..."
                                    try {
                                        val resMsg = withContext(Dispatchers.IO) {
                                            RootEngine.backupHostPartitions(
                                                partitions = listOf("boot", "init_boot", "recovery", "vendor_boot"),
                                                activeSlot = effectiveActiveSlot,
                                                onLog = { addLog(it) },
                                                context = this@MainActivity,
                                                useShizukuRoot = useShizukuRoot
                                            )
                                        }
                                        progressFraction = 1f
                                        isStatusError = false
                                        statusMessage = "بکاپ ذخیره شد: $resMsg"
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Root Backup Error"
                                    } finally {
                                        progressFraction = 0f
                                        isBusy = false
                                    }
                                }
                            },
                            shizukuStatus = shizukuStatusState,
                            shizukuShellOutput = shizukuShellOutput,
                            onRequestOrProbeShizuku = { requestOrProbeShizuku() },
                            onInspectUsbWithShizuku = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val out = withContext(Dispatchers.IO) {
                                            ShizukuEngine.inspectHostUsbAndPropsWithShizuku(this@MainActivity) { addLog(it) }
                                        }
                                        shizukuShellOutput = out
                                        isStatusError = false
                                        statusMessage = "بررسی سخت‌افزار و USB میزبان با Shizuku انجام شد ✅"
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Shizuku Inspect Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onRunShizukuShell = { cmd ->
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val out = withContext(Dispatchers.IO) {
                                            val res = ShizukuEngine.execShell(this@MainActivity, cmd, timeoutSec = 30L)
                                            res.combined.ifBlank { s.adbEmptyOutput }
                                        }
                                        shizukuShellOutput = out
                                        addLog("Shizuku shell [$cmd]:\n$out")
                                        isStatusError = false
                                    } catch (e: Exception) {
                                        shizukuShellOutput = e.message ?: "Error"
                                        isStatusError = true
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onOpenShizukuAppOrSite = { openShizukuAppOrWebsite() },
                            queueTargetMode = queueTargetMode,
                            onQueueTargetModeChange = { queueTargetMode = it },
                            queueItems = queueItems,
                            onPickQueueFilesReplace = { queueMultiPickerReplace.launch(arrayOf("*/*")) },
                            onPickQueueFilesAppend = { queueMultiPickerAppend.launch(arrayOf("*/*")) },
                            onClearQueue = { queueItems.clear() },
                            onToggleQueueItem = { id, checked ->
                                val idx = queueItems.indexOfFirst { it.id == id }
                                if (idx >= 0) queueItems[idx] = queueItems[idx].copy(enabled = checked)
                            },
                            onCycleQueueItemType = { id ->
                                val idx = queueItems.indexOfFirst { it.id == id }
                                if (idx >= 0) {
                                    val allTypes = QueueItemType.values()
                                    val next = allTypes[(queueItems[idx].type.ordinal + 1) % allTypes.size]
                                    queueItems[idx] = queueItems[idx].copy(type = next)
                                }
                            },
                            onMoveQueueItem = { id, delta ->
                                val idx = queueItems.indexOfFirst { it.id == id }
                                val targetIdx = idx + delta
                                if (idx >= 0 && targetIdx in queueItems.indices) {
                                    val item = queueItems.removeAt(idx)
                                    queueItems.add(targetIdx, item)
                                }
                            },
                            onRemoveQueueItem = { id -> queueItems.removeAll { it.id == id } },
                            queueBackupBeforeFlash = queueBackupBeforeFlash,
                            onQueueBackupBeforeFlashChange = { queueBackupBeforeFlash = it },
                            queueWipeCacheAfterZips = queueWipeCacheAfterZips,
                            onQueueWipeCacheChange = { queueWipeCacheAfterZips = it },
                            queuePostReboot = queuePostReboot,
                            onQueuePostRebootChange = { queuePostReboot = it },
                            targetAdbReady = activeAdb != null,
                            targetFastbootReady = activeFastboot != null,
                            targetModeLabel = targetLabel,
                            onExecuteQueueOnHostRoot = {
                                scope.launch {
                                    resetOperationCancellation()
                                    isBusy = true
                                    progressFraction = 0.02f
                                    progressLabel = "اجرای صف Flashify..."
                                    FlashForegroundService.update(
                                        this@MainActivity,
                                        "Root Flashify Queue",
                                        s.notifFlashKeepConnected,
                                        1
                                    )
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            RootEngine.executeHostMultiQueue(
                                                context = this@MainActivity,
                                                items = queueItems.toList(),
                                                activeSlot = effectiveActiveSlot,
                                                createAutoBackup = queueBackupBeforeFlash,
                                                wipeCacheAfterZips = queueWipeCacheAfterZips,
                                                postReboot = queuePostReboot,
                                                onLog = { addLog(it) },
                                                onProgress = { frac, lbl ->
                                                    runOnUiThread {
                                                        progressFraction = frac.coerceIn(0.01f, 1f)
                                                        progressLabel = lbl
                                                    }
                                                },
                                                useShizukuRoot = useShizukuRoot
                                            )
                                        }
                                        progressFraction = 1f
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        addLog("Root Multi-Queue Error: ${e.message}")
                                        progressFraction = 0f
                                        isStatusError = true
                                        statusMessage = e.message ?: "Root Queue Error"
                                    } finally {
                                        FlashForegroundService.stop(this@MainActivity)
                                        resetOperationCancellation()
                                        isBusy = false
                                    }
                                }
                            },
                            onExecuteQueueOnTargetOtg = {
                                val adb = activeAdb
                                val fb = activeFastboot
                                val enabled = queueItems.filter { it.enabled }
                                if (enabled.isEmpty()) return@RootAndToolkitTab
                                scope.launch {
                                    resetOperationCancellation()
                                    isBusy = true
                                    progressFraction = 0.02f
                                    progressLabel = "ارسال صف روی گوشی دوم (OTG)..."
                                    FlashForegroundService.update(
                                        this@MainActivity,
                                        "OTG Multi-Queue Flash",
                                        s.notifFlashKeepConnected,
                                        1
                                    )
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            val zipEntries = enabled.filter { it.type.isZipPackage }
                                            val imgEntries = enabled.filter { !it.type.isZipPackage }
                                            if (imgEntries.isNotEmpty() && fb != null) {
                                                for ((i, img) in imgEntries.withIndex()) {
                                                    if (operationCancelled) throw CancellationException(s.operationCancelledMsg)
                                                    fb.flashUri(
                                                        resolver = contentResolver,
                                                        partition = img.type.defaultPartition,
                                                        uri = img.uri,
                                                        fileName = img.name,
                                                        fileSize = img.size,
                                                        onLog = { addLog(it) },
                                                        onProgress = { sent, total ->
                                                            val frac = ((i.toFloat() + (sent.toFloat() / maxOf(total, 1L))) / enabled.size.toFloat())
                                                            runOnUiThread {
                                                                progressFraction = frac.coerceIn(0.01f, 1f)
                                                                progressLabel = "Fastboot ${img.type.defaultPartition}: ${img.name}"
                                                            }
                                                        },
                                                        isCancelled = { operationCancelled }
                                                    )
                                                }
                                            }
                                            when {
                                                zipEntries.isNotEmpty() && adb != null -> {
                                                    val triples = zipEntries.map { Triple(it.uri, it.name, it.size) }
                                                    adb.flashZipQueueInTarget(
                                                        resolver = contentResolver,
                                                        items = triples,
                                                        wipeCacheAfter = queueWipeCacheAfterZips,
                                                        rebootToSystemAfter = queuePostReboot == PostQueueRebootAction.SYSTEM,
                                                        onLog = { addLog(it) },
                                                        onProgress = { idx, cnt, sent, tot, fname ->
                                                            val frac = (idx.toFloat() + (sent.toFloat() / maxOf(tot, 1L))) / maxOf(cnt, 1).toFloat()
                                                            runOnUiThread {
                                                                progressFraction = frac.coerceIn(0.01f, 1f)
                                                                progressLabel = "[${idx + 1}/$cnt] $fname"
                                                            }
                                                        },
                                                        isCancelled = { operationCancelled }
                                                    )
                                                }
                                                imgEntries.isNotEmpty() && fb != null -> {
                                                    if (queuePostReboot == PostQueueRebootAction.SYSTEM) {
                                                        runCatching { fb.sendCommand("reboot") }
                                                    } else if (queuePostReboot == PostQueueRebootAction.RECOVERY) {
                                                        runCatching { fb.sendCommand("reboot-recovery") }
                                                    }
                                                    "${imgEntries.size} ایمیج در Fastboot گوشی دوم فلش شد ✅"
                                                }
                                                else -> throw IllegalStateException(
                                                    "برای صف ZIP گوشی دوم را در ADB/TWRP (یا اندروید روت‌شده) و برای ایمیج .img در Fastboot متصل کنید."
                                                )
                                            }
                                        }
                                        progressFraction = 1f
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (_: CancellationException) {
                                        addLog(s.operationCancelledMsg)
                                        progressFraction = 0f
                                        statusMessage = s.operationCancelledMsg
                                    } catch (e: Exception) {
                                        addLog("Target Multi-Queue Error: ${e.message}")
                                        progressFraction = 0f
                                        isStatusError = true
                                        statusMessage = e.message ?: "Target Queue Error"
                                    } finally {
                                        FlashForegroundService.stop(this@MainActivity)
                                        resetOperationCancellation()
                                        isBusy = false
                                    }
                                }
                            },
                            selectedSubTab = rootToolkitSubTab,
                            onSelectSubTab = { rootToolkitSubTab = it },
                            terminalSessions = terminalSessions.toList(),
                            activeTerminalSessionId = activeTerminalSessionId,
                            terminalMacros = terminalMacros,
                            onSelectTerminalSession = { activeTerminalSessionId = it },
                            onCreateTerminalSession = {
                                terminalSeqCounter += 1
                                val newId = "sess_$terminalSeqCounter"
                                terminalSessions.add(
                                    TerminalSessionState(
                                        id = newId,
                                        title = "Term $terminalSeqCounter",
                                        mode = TerminalTransportMode.HOST_SHELL,
                                        cwd = TerminalEmulatorEngine.defaultCwd(this@MainActivity),
                                        lines = TerminalEmulatorEngine.initialBannerLines(this@MainActivity, currentLanguage.isRtl)
                                    )
                                )
                                activeTerminalSessionId = newId
                            },
                            onCloseTerminalSession = { sid ->
                                if (terminalSessions.size > 1) {
                                    TerminalEmulatorEngine.cancelSession(sid)
                                    terminalSessions.removeAll { it.id == sid }
                                    if (activeTerminalSessionId == sid && terminalSessions.isNotEmpty()) {
                                        activeTerminalSessionId = terminalSessions.last().id
                                    }
                                }
                            },
                            onChangeTerminalMode = { sid, newMode ->
                                val idx = terminalSessions.indexOfFirst { it.id == sid }
                                if (idx >= 0) {
                                    val s0 = terminalSessions[idx]
                                    val defaultDir = if (newMode == TerminalTransportMode.TARGET_ADB_OTG) "/" else TerminalEmulatorEngine.defaultCwd(this@MainActivity)
                                    terminalSessions[idx] = s0.copy(mode = newMode, cwd = defaultDir)
                                }
                            },
                            onClearTerminalSession = { sid ->
                                val idx = terminalSessions.indexOfFirst { it.id == sid }
                                if (idx >= 0) {
                                    terminalSessions[idx] = terminalSessions[idx].copy(
                                        lines = TerminalEmulatorEngine.initialBannerLines(this@MainActivity, currentLanguage.isRtl)
                                    )
                                }
                            },
                            onCancelTerminalSession = { sid ->
                                TerminalEmulatorEngine.cancelSession(sid)
                                val idx = terminalSessions.indexOfFirst { it.id == sid }
                                if (idx >= 0) {
                                    val cur = terminalSessions[idx]
                                    terminalSessions[idx] = cur.copy(
                                        isRunning = false,
                                        lines = (cur.lines + TerminalLine("^C (Interrupted)", TerminalLineKind.STDERR)).takeLast(500)
                                    )
                                }
                            },
                            onRunTerminalCommand = { sid, cmd ->
                                runTerminalCmdInSession(sid, cmd, forcedMode = null)
                            },
                            onRunTerminalMacro = { sid, macro ->
                                runTerminalCmdInSession(sid, macro.command, forcedMode = macro.mode)
                            },
                            onSaveTerminalMacro = { name, cmd, mode ->
                                val next = terminalMacros + TerminalMacro(
                                    id = "m_${System.currentTimeMillis()}",
                                    name = name,
                                    command = cmd,
                                    mode = mode
                                )
                                terminalMacros = next
                                DiagnosticsAndMacrosEngine.saveMacros(this@MainActivity, next)
                                isStatusError = false
                                statusMessage = "ماکرو «$name» ذخیره شد ✅"
                            },
                            onDeleteTerminalMacro = { macroId ->
                                val next = terminalMacros.filterNot { it.id == macroId }
                                terminalMacros = next
                                DiagnosticsAndMacrosEngine.saveMacros(this@MainActivity, next)
                            },
                            hybridScope = hybridScope,
                            onHybridScopeChange = { hybridScope = it },
                            hybridSnapshot = hybridSnapshot,
                            hybridPartitions = hybridPartitions,
                            hybridMountReport = hybridMountReport,
                            hybridMagiskModules = hybridMagiskModules,
                            onProbeHybridCapabilities = { refreshHybridProbeAsync() },
                            onHybridInstallApk = { hybridApkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                            onHybridPatchFlashVbmeta = { hybridVbmetaPicker.launch(arrayOf("*/*")) },
                            onHybridWipeAppCaches = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.wipeAppCachesNoRoot(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Cache Wipe Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridWipeCacheDalvik = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.wipeCacheAndDalvikHybrid(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                activeFastboot = activeFastboot,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Dalvik Wipe Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridWipeDataReset = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.wipeDataFactoryResetHybrid(
                                                activeAdb = activeAdb,
                                                activeFastboot = activeFastboot,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Factory Reset Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridLoadPartitions = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val list = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.listBlockPartitions(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb
                                            )
                                        }
                                        hybridPartitions = list
                                        isStatusError = false
                                        statusMessage = "${list.size} پارتیشن شناسایی شد ✅"
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Partition Scan Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridBackupPartitions = { selectedParts ->
                                scope.launch {
                                    isBusy = true
                                    progressFraction = 0.25f
                                    progressLabel = "بکاپ پارتیشن‌های انتخاب‌شده..."
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.backupPartitionsHybrid(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                partitions = selectedParts,
                                                activeSlot = effectiveActiveSlot,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        progressFraction = 1f
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Hybrid Backup Error"
                                    } finally {
                                        progressFraction = 0f
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridBackupUserApks = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.backupUserApksNoRoot(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "APK Backup Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridInspectMounts = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val report = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.inspectMountsAndSlots(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                activeFastboot = activeFastboot
                                            )
                                        }
                                        hybridMountReport = report
                                        isStatusError = false
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Mount Inspect Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridSwitchSlot = { targetSlot ->
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.switchAbSlot(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                targetSlot = targetSlot,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                activeFastboot = activeFastboot,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        refreshHybridProbeAsync()
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Slot Switch Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridLoadMagiskModules = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val mods = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.listMagiskModules(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb
                                            )
                                        }
                                        hybridMagiskModules = mods
                                        isStatusError = false
                                        statusMessage = "${mods.size} ماژول Magisk/KSU یافت شد ✅"
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Modules Read Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridToggleMagiskModule = { modId, disable ->
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.toggleMagiskModule(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                moduleId = modId,
                                                disable = disable,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        hybridMagiskModules = hybridMagiskModules.map {
                                            if (it.id == modId) it.copy(disabled = disable) else it
                                        }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Module Toggle Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridDisableAllModules = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.disableAllMagiskModulesRescue(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        hybridMagiskModules = hybridMagiskModules.map { it.copy(disabled = true) }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Rescue Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridFixSelinux = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.fixSelinuxContexts(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "SELinux Fix Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridRescueLockscreen = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.rescueLockscreenDb(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Lockscreen Rescue Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onHybridExecutePower = { target ->
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            HybridRecoveryEngine.executePowerAction(
                                                context = this@MainActivity,
                                                scope = hybridScope,
                                                target = target,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                activeFastboot = activeFastboot,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Power Action Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            proTargetOtg = proTargetOtg,
                            onProTargetOtgChange = { proTargetOtg = it },
                            knoxReport = knoxReport,
                            onInspectKnox = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val rep = withContext(Dispatchers.IO) {
                                            AppManagerAndKnoxEngine.inspectKnoxState(
                                                context = this@MainActivity,
                                                onTargetOtg = proTargetOtg,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb
                                            )
                                        }
                                        knoxReport = rep
                                        isStatusError = false
                                        statusMessage = "وضعیت Knox خوانده شد (warranty_bit=${rep.warrantyBit}) ✅"
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Knox Inspect Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onApplyKnoxSpoof = { persistOnBoot ->
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            AppManagerAndKnoxEngine.applyKnoxRuntimeSpoof0x0(
                                                context = this@MainActivity,
                                                onTargetOtg = proTargetOtg,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                persistOnBoot = persistOnBoot,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        val updated = withContext(Dispatchers.IO) {
                                            runCatching {
                                                AppManagerAndKnoxEngine.inspectKnoxState(
                                                    context = this@MainActivity,
                                                    onTargetOtg = proTargetOtg,
                                                    rootGranted = rootStatusState.isGranted,
                                                    activeAdb = activeAdb
                                                )
                                            }.getOrNull()
                                        }
                                        if (updated != null) knoxReport = updated
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Knox Spoof Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            onRevertKnoxSpoof = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            AppManagerAndKnoxEngine.revertKnoxSpoof(
                                                context = this@MainActivity,
                                                onTargetOtg = proTargetOtg,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        val updated = withContext(Dispatchers.IO) {
                                            runCatching {
                                                AppManagerAndKnoxEngine.inspectKnoxState(
                                                    context = this@MainActivity,
                                                    onTargetOtg = proTargetOtg,
                                                    rootGranted = rootStatusState.isGranted,
                                                    activeAdb = activeAdb
                                                )
                                            }.getOrNull()
                                        }
                                        if (updated != null) knoxReport = updated
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Knox Revert Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            vitalBackupSummary = vitalBackupSummary,
                            onRunVitalBackup = {
                                scope.launch {
                                    isBusy = true
                                    progressFraction = 0.2f
                                    progressLabel = "بکاپ پارتیشن‌های حیاتی IMEI/EFS با SHA-256..."
                                    try {
                                        val summary = withContext(Dispatchers.IO) {
                                            PayloadDumperEngine.backupVitalPartitionsWithSha256(
                                                context = this@MainActivity,
                                                onTargetOtg = proTargetOtg,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        vitalBackupSummary = summary
                                        progressFraction = 1f
                                        isStatusError = false
                                        statusMessage = "${summary.entries.size} پارتیشن IMEI/EFS با SHA-256 بکاپ گرفته شد ✅"
                                    } catch (e: Exception) {
                                        addLog("Vital Backup Error: ${e.message}")
                                        isStatusError = true
                                        statusMessage = e.message ?: "Vital Backup Error"
                                    } finally {
                                        progressFraction = 0f
                                        isBusy = false
                                    }
                                }
                            },
                            bootloopDiagnosis = bootloopDiagnosis,
                            onRunBootloopAnalyzer = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val res = withContext(Dispatchers.IO) {
                                            DiagnosticsAndMacrosEngine.analyzeBootloop(
                                                context = this@MainActivity,
                                                onTargetOtg = proTargetOtg,
                                                rootGranted = rootStatusState.isGranted,
                                                activeAdb = activeAdb,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        bootloopDiagnosis = res
                                        isStatusError = false
                                        statusMessage = if (currentLanguage.isRtl) res.headlineFa else res.headlineEn
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Bootloop Analyzer Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            hostUnrootProbe = hostUnrootProbe,
                            onProbeHostUnrootAndBackups = {
                                scope.launch {
                                    isBusy = true
                                    try {
                                        val refreshedRoot = if (!rootStatusState.optInEnabled) {
                                            toggleRootOptIn(true)
                                            rootStatusState
                                        } else {
                                            withContext(Dispatchers.IO) {
                                                RootEngine.probeRootStatus(true) { addLog(it) }
                                            }.also { rootStatusState = it }
                                        }
                                        val probe = withContext(Dispatchers.IO) {
                                            StockRestoreAndPatchEngine.probeHostCleanUnrootState(
                                                context = this@MainActivity,
                                                useShizukuRoot = useShizukuRoot,
                                                rootStatus = refreshedRoot
                                            )
                                        }
                                        hostUnrootProbe = probe
                                        isStatusError = false
                                        statusMessage = probe.summaryFa
                                        addLog("Host Unroot Probe: ${probe.summaryFa}")
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Root Probe Error"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            stockBlSlot = stockBlFile?.let { StockSlotSummary(it.name, it.size) },
                            stockOfficialApSlot = stockOfficialApFile?.let { StockSlotSummary(it.name, it.size) },
                            stockPatchedApSlot = stockPatchedApFile?.let { StockSlotSummary(it.name, it.size) },
                            stockCpSlot = stockCpFile?.let { StockSlotSummary(it.name, it.size) },
                            stockCscSlot = stockCscFile?.let { StockSlotSummary(it.name, it.size) },
                            stockOfficialApInspect = stockOfficialApInspect,
                            stockPatchedApInspect = stockPatchedApInspect,
                            extractedBootTarResult = extractedBootTarResult,
                            onPickStockSlotFile = { slotKey ->
                                pendingStockPickKey = slotKey
                                stockRestoreFilePicker.launch(arrayOf("*/*"))
                            },
                            onClearStockSlotFile = { slotKey ->
                                when (slotKey) {
                                    "BL" -> stockBlFile = null
                                    "AP_OFFICIAL" -> {
                                        stockOfficialApFile = null
                                        stockOfficialApInspect = null
                                        extractedBootTarResult = null
                                    }
                                    "AP_PATCHED" -> {
                                        stockPatchedApFile = null
                                        stockPatchedApInspect = null
                                    }
                                    "CP" -> stockCpFile = null
                                    "CSC" -> stockCscFile = null
                                }
                            },
                            onExtractBootTarFromAp = {
                                val ap = stockOfficialApFile ?: return@RootAndToolkitTab
                                scope.launch {
                                    resetOperationCancellation()
                                    isBusy = true
                                    progressFraction = 0.05f
                                    progressLabel = "استخراج boot/init_boot از ${ap.name}..."
                                    try {
                                        val res = withContext(Dispatchers.IO) {
                                            StockRestoreAndPatchEngine.extractBootTarForMagiskPatching(
                                                context = this@MainActivity,
                                                apUri = ap.uri,
                                                apFileName = ap.name,
                                                onLog = { addLog(it) },
                                                onProgress = { scanned, total ->
                                                    if (total > 0L) {
                                                        val frac = (scanned.toFloat() / total.toFloat()).coerceIn(0.05f, 0.98f)
                                                        runOnUiThread { progressFraction = frac }
                                                    }
                                                },
                                                isCancelled = { operationCancelled }
                                            )
                                        }
                                        extractedBootTarResult = res
                                        progressFraction = 1f
                                        isStatusError = false
                                        statusMessage = "${res.outputFileName} آماده پچ در Magisk شد ✅"
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Boot Extract Error"
                                        addLog("Boot Extract Error: ${e.message}")
                                    } finally {
                                        progressFraction = 0f
                                        resetOperationCancellation()
                                        isBusy = false
                                    }
                                }
                            },
                            onLaunchRootManagerApp = {
                                try {
                                    val launched = StockRestoreAndPatchEngine.launchRootManagerApp(this@MainActivity)
                                    isStatusError = false
                                    statusMessage = "$launched باز شد ✅"
                                } catch (e: Exception) {
                                    isStatusError = true
                                    statusMessage = e.message ?: "Magisk Launch Error"
                                }
                            },
                            onRouteStockPackageToFlashTab = { usePatchedAp ->
                                val chosenAp = if (usePatchedAp) stockPatchedApFile else stockOfficialApFile
                                if (chosenAp == null) {
                                    isStatusError = true
                                    statusMessage = "ابتدا فایل AP موردنظر را انتخاب کنید."
                                    return@RootAndToolkitTab
                                }
                                slotFiles["AP"] = chosenAp
                                stockBlFile?.let { slotFiles["BL"] = it }
                                stockCpFile?.let { slotFiles["CP"] = it }
                                stockCscFile?.let { slotFiles["CSC"] = it }
                                scannedPartitions = emptyList()
                                excludedPartitionKeys.clear()
                                selectedTab = 0
                                flashSubTab = 0
                                isStatusError = false
                                statusMessage = if (usePatchedAp) {
                                    "پکیج AP پچ‌شده + BL/CP/CSC در تب فلش بارگذاری شد ✅ (کلین اینستال رام رسمی روت‌شده آماده است!)"
                                } else {
                                    "پکیج رام استوک تمیز در تب فلش بارگذاری شد ✅"
                                }
                                addLog("Stock Router -> Tab 0 (usePatched=$usePatchedAp): $statusMessage")
                            },
                            selfRestoreBootSlot = selfRestoreBootFile?.let { StockSlotSummary(it.name, it.size) },
                            selfRestoreRomZipSlot = selfRestoreRomZipFile?.let { StockSlotSummary(it.name, it.size) },
                            selfRestoreMagiskZipSlot = selfRestoreMagiskZipFile?.let { StockSlotSummary(it.name, it.size) },
                            onPickSelfRestoreFile = { slotKey ->
                                pendingStockPickKey = slotKey
                                stockRestoreFilePicker.launch(arrayOf("*/*"))
                            },
                            onClearSelfRestoreFile = { slotKey ->
                                when (slotKey) {
                                    "SELF_BOOT" -> selfRestoreBootFile = null
                                    "SELF_ROM_ZIP" -> selfRestoreRomZipFile = null
                                    "SELF_MAGISK_ZIP" -> selfRestoreMagiskZipFile = null
                                }
                            },
                            onExecuteCleanSelfRestore = { targetPart, useMagBackup, wipeMods, wipeCacheDalvik, rebootRec ->
                                scope.launch {
                                    isBusy = true
                                    progressFraction = 0.25f
                                    progressLabel = "اجرای Clean Unroot / بازگشت به استوک..."
                                    try {
                                        val msg = withContext(Dispatchers.IO) {
                                            StockRestoreAndPatchEngine.performCleanSelfUnrootAndRestore(
                                                context = this@MainActivity,
                                                useShizukuRoot = useShizukuRoot,
                                                targetBootPartition = targetPart,
                                                useMagiskStockBackup = useMagBackup,
                                                customStockBootUri = selfRestoreBootFile?.uri,
                                                customStockBootName = selfRestoreBootFile?.name.orEmpty(),
                                                stockRomZipUri = selfRestoreRomZipFile?.uri,
                                                stockRomZipName = selfRestoreRomZipFile?.name.orEmpty(),
                                                optionalMagiskZipUri = selfRestoreMagiskZipFile?.uri,
                                                optionalMagiskZipName = selfRestoreMagiskZipFile?.name.orEmpty(),
                                                wipeModulesAndDataAdb = wipeMods,
                                                wipeDalvikAndCache = wipeCacheDalvik,
                                                rebootToRecovery = rebootRec,
                                                onLog = { addLog(it) }
                                            )
                                        }
                                        progressFraction = 1f
                                        isStatusError = false
                                        statusMessage = msg
                                    } catch (e: Exception) {
                                        isStatusError = true
                                        statusMessage = e.message ?: "Clean Unroot Error"
                                        addLog("Clean Unroot Error: ${e.message}")
                                    } finally {
                                        progressFraction = 0f
                                        isBusy = false
                                    }
                                }
                            },
                            hostPassiveCscReport = hostPassiveCscReport,
                            rootCscReport = rootCscReport,
                            rootCscCodeInput = rootCscCodeInput,
                            onRootCscCodeInputChange = { rootCscCodeInput = it },
                            onInspectRootCsc = {
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val report = withContext(Dispatchers.IO) {
                                                SamsungCscEngine.inspectRootHostCsc(
                                                    context = this@MainActivity,
                                                    useShizukuRoot = useShizukuRoot,
                                                    onLog = { addLog(it) }
                                                )
                                            }
                                            rootCscReport = report
                                            isStatusError = false
                                            statusMessage = if (currentLanguage.isRtl) {
                                                "بررسی EFS/CSC همین گوشی انجام شد: ${report.activeCsc.ifBlank { "?" }} (${report.availableFirmwareCscs.size} کد رام) ✅"
                                            } else {
                                                "Host CSC/EFS read: ${report.activeCsc.ifBlank { "?" }} (${report.availableFirmwareCscs.size} firmware CSCs) ✅"
                                            }
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "Root CSC Inspect Error"
                                            addLog("Root CSC Inspect Error: ${e.message}")
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onApplyRootCsc = { code, updateEfs, useResetprop, persistBoot ->
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val msg = withContext(Dispatchers.IO) {
                                                SamsungCscEngine.applyRootHostCsc(
                                                    context = this@MainActivity,
                                                    useShizukuRoot = useShizukuRoot,
                                                    targetCsc = code,
                                                    updateEfsFiles = updateEfs,
                                                    applyResetprop = useResetprop,
                                                    persistAcrossBoots = persistBoot,
                                                    onLog = { addLog(it) }
                                                )
                                            }
                                            rootCscReport = runCatching {
                                                withContext(Dispatchers.IO) {
                                                    SamsungCscEngine.inspectRootHostCsc(this@MainActivity, useShizukuRoot) { }
                                                }
                                            }.getOrNull() ?: rootCscReport
                                            isStatusError = false
                                            statusMessage = msg
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "Root CSC Apply Error"
                                            addLog("Root CSC Apply Error: ${e.message}")
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onRestoreRootCsc = {
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val msg = withContext(Dispatchers.IO) {
                                                SamsungCscEngine.restoreRootHostCscBackup(
                                                    context = this@MainActivity,
                                                    useShizukuRoot = useShizukuRoot,
                                                    onLog = { addLog(it) }
                                                )
                                            }
                                            isStatusError = false
                                            statusMessage = msg
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "Root CSC Restore Error"
                                            addLog("Root CSC Restore Error: ${e.message}")
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onLaunchLocalPreconfigDirect = {
                                val (ok, msg) = SamsungCscEngine.launchLocalPreconfigDirect(this@MainActivity)
                                isStatusError = !ok
                                statusMessage = if (ok) {
                                    if (currentLanguage.isRtl) "منوی Preconfig همین گوشی باز شد ✅" else msg
                                } else {
                                    if (currentLanguage.isRtl) "باز کردن مستقیم Preconfig در این رام محدود است؛ از تغییر CSC روت‌شده، Shizuku یا شماره‌گیر *#272*IMEI# استفاده کنید." else msg
                                }
                                addLog("Local Preconfig Direct: $msg")
                            },
                            onLaunchPreconfigShizuku = onLaunchPreconfigAction,
                            onOpenDialerCode = { code -> openDialerCode(code) },
                            onRebootHostRoot = {
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            withContext(Dispatchers.IO) {
                                                RootEngine.execPrivileged(this@MainActivity, useShizukuRoot, "sync && reboot", 10L)
                                            }
                                            isStatusError = false
                                            statusMessage = if (currentLanguage.isRtl) "دستور ریبوت سیستم ارسال شد." else "System reboot triggered."
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "Reboot Error"
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            discoveredPatchFiles = discoveredPatchFiles,
                            onScanPatchFolderSaf = { patchFinderTreePicker.launch(null) },
                            onScanPatchFilesRoot = {
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        progressFraction = 0.35f
                                        progressLabel = if (currentLanguage.isRtl) "اسکن عمیق روت..." else "Root deep scanning..."
                                        try {
                                            val found = withContext(Dispatchers.IO) {
                                                PatchFinderEngine.scanDeviceWithRoot(
                                                    context = this@MainActivity,
                                                    useShizukuRoot = useShizukuRoot,
                                                    onLog = { addLog(it) }
                                                )
                                            }
                                            discoveredPatchFiles = found
                                            isStatusError = false
                                            statusMessage = if (currentLanguage.isRtl) {
                                                "اسکن عمیق روت تمام شد: ${found.size} فایل یافت و دسته‌بندی شد ✅"
                                            } else {
                                                "Root scan complete: ${found.size} files categorized ✅"
                                            }
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "Root Scan Error"
                                            addLog("Root Patch Scan Error: ${e.message}")
                                        } finally {
                                            progressFraction = 0f
                                            progressLabel = ""
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onClearPatchFinder = { discoveredPatchFiles = emptyList() },
                            onComputePatchSha256 = { item ->
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val hash = withContext(Dispatchers.IO) {
                                                PatchFinderEngine.computeSha256Short(this@MainActivity, useShizukuRoot, item)
                                            }
                                            discoveredPatchFiles = discoveredPatchFiles.map {
                                                if (it.id == item.id) it.copy(sha256Short = hash) else it
                                            }
                                            isStatusError = false
                                            statusMessage = "SHA-256 (${item.name}): $hash"
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "SHA-256 Error"
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onCopyPatchPath = { path ->
                                copyTextToClipboard("Patch Path", path, if (currentLanguage.isRtl) "مسیر فایل کپی شد ✅" else "Path copied ✅")
                            },
                            onSendPatchToQueue = { item ->
                                val uri = item.uri
                                if (uri != null) {
                                    val newQueueItem = MultiFlashQueueItem(
                                        id = "${System.currentTimeMillis()}_${item.name.hashCode()}",
                                        uri = uri,
                                        name = item.name,
                                        size = item.sizeBytes,
                                        type = RootEngine.classifyQueueFile(item.name),
                                        enabled = true
                                    )
                                    queueItems.add(newQueueItem)
                                    rootToolkitSubTab = 0
                                    isStatusError = false
                                    statusMessage = if (currentLanguage.isRtl) {
                                        "${item.name} به صف فلش (Flashify) اضافه شد ✅"
                                    } else {
                                        "${item.name} added to Multi-Queue ✅"
                                    }
                                }
                            },
                            buildPropSource = buildPropSource,
                            onBuildPropSourceChange = { buildPropSource = it },
                            buildPropEntries = buildPropEntries,
                            onLoadBuildProp = { src ->
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val list = withContext(Dispatchers.IO) {
                                                BuildPropEngine.loadProperties(
                                                    context = this@MainActivity,
                                                    source = src,
                                                    hasRootOrShizukuRoot = rootStatusState.isGranted || shizukuStatusState.isRootMode,
                                                    useShizukuRoot = useShizukuRoot,
                                                    onLog = { addLog(it) }
                                                )
                                            }
                                            buildPropEntries = list
                                            isStatusError = false
                                            statusMessage = if (currentLanguage.isRtl) {
                                                "${list.size} پراپرتی از ${src.labelFa} بارگذاری شد ✅"
                                            } else {
                                                "Loaded ${list.size} properties from ${src.labelEn} ✅"
                                            }
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "build.prop Load Error"
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onBackupBuildProps = {
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val msg = withContext(Dispatchers.IO) {
                                                BuildPropEngine.backupBuildPropToSdcard(this@MainActivity, useShizukuRoot) { addLog(it) }
                                            }
                                            isStatusError = false
                                            statusMessage = msg
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "build.prop Backup Error"
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onExportBuildPropsSaf = {
                                buildPropExportLauncher.launch("${buildPropSource.name.lowercase(Locale.US)}_build.prop")
                            },
                            onApplyBuildPropResetprop = { key, value ->
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val msg = withContext(Dispatchers.IO) {
                                                BuildPropEngine.applyResetprop(this@MainActivity, useShizukuRoot, key, value) { addLog(it) }
                                            }
                                            isStatusError = false
                                            statusMessage = msg
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "resetprop Error"
                                            addLog("resetprop Error: ${e.message}")
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onSaveBuildPropModule = { key, value ->
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val msg = withContext(Dispatchers.IO) {
                                                BuildPropEngine.upsertSystemlessModuleProp(this@MainActivity, useShizukuRoot, key, value) { addLog(it) }
                                            }
                                            isStatusError = false
                                            statusMessage = msg
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "Systemless Module Error"
                                            addLog("Systemless Module Error: ${e.message}")
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onEditBuildPropLegacy = { key, value ->
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val msg = withContext(Dispatchers.IO) {
                                                BuildPropEngine.editLegacySystemBuildProp(this@MainActivity, useShizukuRoot, key, value) { addLog(it) }
                                            }
                                            isStatusError = false
                                            statusMessage = msg
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "Direct build.prop Error"
                                            addLog("Direct build.prop Error: ${e.message}")
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onRemoveBuildPropModule = {
                                if (!isBusy) {
                                    scope.launch {
                                        isBusy = true
                                        try {
                                            val msg = withContext(Dispatchers.IO) {
                                                BuildPropEngine.removeSystemlessModule(this@MainActivity, useShizukuRoot) { addLog(it) }
                                            }
                                            isStatusError = false
                                            statusMessage = msg
                                        } catch (e: Exception) {
                                            isStatusError = true
                                            statusMessage = e.message ?: "Remove Module Error"
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                            onCopyBuildPropLine = { line ->
                                copyTextToClipboard("build.prop", line, if (currentLanguage.isRtl) "خط پراپرتی کپی شد ✅" else "Property copied ✅")
                            },
                            onBridgeAction = ::handleBridgeAction,
                            formatBytes = ::formatBytes
                        )
                    }

                    3 -> GuideTab(s = s, onBridgeAction = ::handleBridgeAction)
                    4 -> LogsTab(
                        s = s,
                        onOpenBugReport = { showBugReportDialog = true }
                    )
                    else -> SettingsAndAboutTab(
                        s = s,
                        selectedLanguage = currentLanguage,
                        onSelectLanguage = { setAppLanguage(it, markInitialChosen = true) },
                        rootStatus = rootStatusState,
                        onToggleRootOptIn = { toggleRootOptIn(it) },
                        onProbeRootNow = { probeRootAccessAsync() },
                        shizukuStatus = shizukuStatusState,
                        onRequestOrProbeShizuku = { requestOrProbeShizuku() },
                        onOpenShizukuAppOrSite = { openShizukuAppOrWebsite() },
                        autoCheckUpdates = autoCheckUpdates,
                        onAutoCheckUpdatesChange = { persistAutoCheckUpdates(it) },
                        isCheckingUpdate = isCheckingUpdate,
                        updateCheckResult = updateCheckResult,
                        updateCheckError = updateCheckError,
                        onCheckUpdatesNow = { runUpdateCheck(quiet = false) },
                        driverSnapshot = driverCoreSnapshot ?: DriverCoreUpdaterEngine.builtInInitialSnapshot(),
                        isCheckingDriverCores = isCheckingDriverCores,
                        updatingDriverCoreId = updatingDriverCoreId,
                        downloadingDriverPkgId = downloadingDriverPkgId,
                        driverDownloadProgress = driverDownloadProgress,
                        driverCoreStatusNote = driverCoreStatusNote,
                        driverCoreStatusError = driverCoreStatusError,
                        driverCoreCheckSource = driverCoreCheckSource,
                        focusDriverCoresRequest = focusDriverCoresRequest,
                        onCheckDriverCoreUpdates = { runDriverCoreUpdateCheck(quiet = false) },
                        onUpdateDriverCore = { core -> updateDriverCoresByIds(setOf(core.id), core.categoryBadge) },
                        onUpdateAllOutdatedDriverCores = {
                            val outdatedIds = driverCoreSnapshot?.cores?.filter { it.hasUpdate }?.map { it.id }?.toSet().orEmpty()
                            updateDriverCoresByIds(outdatedIds, "${outdatedIds.size} cores")
                        },
                        onResetDriverCores = { resetDriverCoresToBuiltIn() },
                        onDownloadDriverPcPackage = { pkg -> downloadOfficialPcDriverPkg(pkg) },
                        onOpenBugReport = { showBugReportDialog = true },
                        onShowDisclaimer = { showDisclaimerDialog = true },
                        onOpenRepo = { openExternalUrl(GITHUB_REPO_URL) },
                        onOpenReleases = { openExternalUrl(GITHUB_RELEASES_URL) }
                    )
                    }
                }
            }
        }
    }

    @Composable
    private fun KeepAliveTabHost(
        selectedKey: Int,
        keys: List<Int>,
        modifier: Modifier = Modifier,
        content: @Composable (Int) -> Unit
    ) {
        val visited = remember { mutableStateMapOf<Int, Boolean>() }
        visited[selectedKey] = true
        val activeOrder = keys.filter { visited[it] == true }

        Layout(
            modifier = modifier,
            content = {
                activeOrder.forEach { tabKey ->
                    key(tabKey) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            content(tabKey)
                        }
                    }
                }
            }
        ) { measurables, constraints ->
            val activeIdx = activeOrder.indexOf(selectedKey)
            val activePlaceable = if (activeIdx in measurables.indices) {
                measurables[activeIdx].measure(constraints)
            } else null
            layout(constraints.maxWidth, constraints.maxHeight) {
                activePlaceable?.placeRelative(0, 0)
            }
        }
    }

    @Composable
    private fun OperationProgressBanner(
        s: UiStrings,
        isBusy: Boolean,
        progressFraction: Float,
        progressLabel: String,
        cancelRequestedUi: Boolean,
        onCancel: () -> Unit
    ) {
        if (progressFraction <= 0f && !isBusy) return
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = progressLabel.ifBlank { s.processing },
                    fontSize = 12.sp,
                    color = if (cancelRequestedUi) Color(0xFFFCA5A5) else Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${(progressFraction * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF60A5FA)
                )
                if (isBusy) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !cancelRequestedUi,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = s.cancelBtn,
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = s.cancelBtn,
                            fontSize = 11.sp,
                            color = Color(0xFFFCA5A5),
                            maxLines = 1
                        )
                    }
                }
            }
            if (progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
            }
        }
    }

    @Composable
    private fun LanguagePickerDialog(
        s: UiStrings,
        selectedLanguage: AppLanguage,
        mandatory: Boolean,
        onSelectLanguage: (AppLanguage) -> Unit,
        onDismiss: () -> Unit
    ) {
        AlertDialog(
            onDismissRequest = { if (!mandatory) onDismiss() },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = {
                Icon(
                    Icons.Default.Language,
                    contentDescription = null,
                    tint = Color(0xFF60A5FA),
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = s.langDialogTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.langDialogSubtitle,
                        fontSize = 11.sp,
                        lineHeight = 17.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.values().toList().chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { lang ->
                                    val isSel = lang == selectedLanguage
                                    if (isSel) {
                                        Button(
                                            onClick = { onSelectLanguage(lang) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(lang.nativeName, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(lang.code.uppercase(Locale.US), fontSize = 9.sp, color = Color(0xFFDBEAFE))
                                            }
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onSelectLanguage(lang) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(lang.nativeName, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(lang.englishName, fontSize = 9.sp, color = Color(0xFF94A3B8), maxLines = 1)
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (!mandatory) {
                    OutlinedButton(onClick = onDismiss) {
                        Text(s.closeBtn, fontSize = 12.sp)
                    }
                }
            }
        )
    }

    @Composable
    private fun SafetyDisclaimerDialog(
        s: UiStrings,
        mandatory: Boolean,
        onAccept: () -> Unit,
        onCloseOnly: () -> Unit
    ) {
        var checked by remember { mutableStateOf(!mandatory) }

        AlertDialog(
            onDismissRequest = { if (!mandatory) onCloseOnly() },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = s.disclaimerTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = s.disclaimerLead,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(text = s.disclaimerBullet1, fontSize = 12.sp, lineHeight = 19.sp)
                    Text(text = s.disclaimerBullet2, fontSize = 12.sp, lineHeight = 19.sp)
                    Text(text = s.disclaimerBullet3, fontSize = 12.sp, lineHeight = 19.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0B1220), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { checked = it })
                        Text(
                            text = s.disclaimerCheckbox,
                            fontSize = 12.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onAccept,
                    enabled = checked,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text(s.disclaimerConfirm)
                }
            },
            dismissButton = if (!mandatory) {
                {
                    OutlinedButton(onClick = onCloseOnly) {
                        Text(s.closeBtn)
                    }
                }
            } else null
        )
    }

    @Composable
    private fun UsbConnectionCard(
        s: UiStrings,
        enhancedSpeed: Boolean,
        onBrowseUsbFlash: () -> Unit
    ) {
        val connected = activeBinding != null || activeDownloadMode != null || activeAdb != null

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (connected) s.usbConnectedTitle else s.usbStatusTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        color = if (connected) Color(0xFF34D399) else Color.White,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    if (connected) {
                        OutlinedButton(
                            onClick = { disconnectActive() },
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.UsbOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.usbDisconnect, fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = {
                                refreshUsbDevices()
                                val best = attachedDevices.minByOrNull { usbConnectPriority(it) }
                                if (best != null) {
                                    if (NativeUsbCore.detectProtocol(best) == DetectedProtocol.USB_MASS_STORAGE) {
                                        val desc = NativeUsbCore.describeDevice(best)
                                        isStatusError = false
                                        statusMessage = s.usbMassStorageStatus(desc)
                                        onBrowseUsbFlash()
                                    } else {
                                        requestPermissionAndConnect(best)
                                    }
                                } else {
                                    addLog("OTG scan: no device attached (plug OTG adapter into host phone, regular cable into target phone).")
                                }
                            },
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.usbScanConnect, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }

                Text(
                    text = statusMessage,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = if (isStatusError) Color(0xFFFCA5A5) else Color(0xFF94A3B8),
                    maxLines = if (isStatusError) 6 else 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (connected && activeAdb != null && adbModeState.isNotBlank()) {
                    Text(
                        text = s.adbModeBadge(adbModeState),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (adbModeState.equals("sideload", ignoreCase = true)) {
                            Color(0xFFFCD34D)
                        } else {
                            Color(0xFF34D399)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val boundDriver = activeBinding?.driverProfile?.driverLabel
                if (connected && !boundDriver.isNullOrBlank()) {
                    Text(
                        text = s.usbDriverLabel(boundDriver),
                        fontSize = 11.sp,
                        color = Color(0xFF60A5FA),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                lowLevelProbeResult?.let { ll ->
                    if (connected) {
                        Text(
                            text = "${ll.headline} · ${ll.chipName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFBBF24),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!connected && attachedDeviceSummaries.isNotEmpty()) {
                    HorizontalDivider(color = Color(0xFF1E293B))
                    attachedDeviceSummaries.forEach { summary ->
                        val isMassStorage = summary.protocol == DetectedProtocol.USB_MASS_STORAGE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = summary.description,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFE2E8F0)
                                )
                                Text(
                                    text = "${s.usbDetectedProto(summary.protocol.name)} · ${summary.driverLabel}",
                                    fontSize = 11.sp,
                                    color = if (isMassStorage) Color(0xFF34D399) else Color(0xFF60A5FA),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    if (isMassStorage) {
                                        onBrowseUsbFlash()
                                    } else {
                                        requestPermissionAndConnect(summary.device)
                                    }
                                },
                                enabled = !isBusy
                            ) {
                                Text(
                                    text = if (isMassStorage) "SAF" else s.usbConnect,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (attachedDeviceSummaries.any { it.protocol == DetectedProtocol.USB_MASS_STORAGE }) {
                        OutlinedButton(
                            onClick = onBrowseUsbFlash,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF34D399))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.usbBrowseFlashBtn, fontSize = 12.sp, color = Color(0xFF34D399), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (!connected) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0B1220), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .clickable { showWirelessPanel = !showWirelessPanel }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Wifi,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = s.usbWirelessToggleTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (showWirelessPanel) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = showWirelessPanel) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = wirelessHost,
                                    onValueChange = { wirelessHost = it },
                                    label = { Text(s.wirelessIpLabel, fontSize = 11.sp) },
                                    textStyle = TextStyle(textDirection = TextDirection.Ltr),
                                    singleLine = true,
                                    modifier = Modifier.weight(1.5f)
                                )
                                OutlinedTextField(
                                    value = wirelessPort,
                                    onValueChange = { wirelessPort = it },
                                    label = { Text(s.wirelessPortLabel, fontSize = 11.sp) },
                                    textStyle = TextStyle(textDirection = TextDirection.Ltr),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { connectWirelessDownloadMode(wirelessHost, wirelessPort, enhancedSpeed) },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("NetOdin (13579)", fontSize = 11.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = { connectWirelessAdbMode(wirelessHost, wirelessPort) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("ADB Wi-Fi (5555)", fontSize = 11.sp, maxLines = 1)
                                }
                            }
                            Text(
                                text = if (currentLanguage.isRtl) {
                                    "بدون نیاز به OTG: برای اندروید/ریکاوری از پورت 5555 (ADB Wi-Fi) و برای Download Mode سامسونگ از پورت 13579 (NetOdin) استفاده کنید."
                                } else {
                                    "No-OTG Wireless: use port 5555 for ADB Wi-Fi (Android / Custom Recovery) or 13579 for Samsung NetOdin."
                                },
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8),
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                // Quick shortcut to USB Driver Core Updater & Downloader
                val coreSnap = driverCoreSnapshot
                val outdatedCoresCount = coreSnap?.cores?.count { it.hasUpdate } ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (outdatedCoresCount > 0) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFF0B1220),
                            RoundedCornerShape(10.dp)
                        )
                        .border(
                            1.dp,
                            if (outdatedCoresCount > 0) Color(0xFF10B981).copy(alpha = 0.65f) else Color(0xFF1E293B),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            focusDriverCoresRequest += 1
                            selectedTab = 5
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Memory,
                            contentDescription = null,
                            tint = if (outdatedCoresCount > 0) Color(0xFF34D399) else Color(0xFF60A5FA),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                outdatedCoresCount > 0 && currentLanguage.isRtl ->
                                    "آپدیت جدید برای $outdatedCoresCount هسته درایور USB موجود است!"
                                outdatedCoresCount > 0 ->
                                    "$outdatedCoresCount USB driver core update(s) ready!"
                                currentLanguage.isRtl ->
                                    "هسته‌های درایور USB (${coreSnap?.cores?.size ?: 8} هسته · آپدیت و دانلود)"
                                else ->
                                    "USB Driver Cores (${coreSnap?.cores?.size ?: 8} cores · Updater)"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (outdatedCoresCount > 0) Color(0xFF34D399) else Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = if (outdatedCoresCount > 0) Color(0xFF34D399) else Color(0xFF94A3B8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    @Composable
    private fun SafFlashBrowserDialog(
        s: UiStrings,
        entries: List<SafTreeFileEntry>,
        onPickAnotherFolder: () -> Unit,
        onAutoLoadSamsungSlots: () -> Unit,
        onAssignEntry: (SafTreeFileEntry, String) -> Unit,
        onDismiss: () -> Unit
    ) {
        val samCount = listOf("BL", "AP", "CP", "CSC", "UMS").count { key ->
            entries.any { it.detectedSlot == key }
        }
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = {
                Icon(
                    Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = s.safBrowserTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = s.safBrowserDesc,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = Color(0xFF94A3B8)
                    )
                    if (samCount > 0) {
                        Button(
                            onClick = onAutoLoadSamsungSlots,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.safBrowserAutoFillSamBtn(samCount),
                                fontSize = 12.sp,
                                maxLines = 2
                            )
                        }
                    }
                    if (entries.isEmpty()) {
                        Text(
                            text = s.safBrowserEmpty,
                            fontSize = 12.sp,
                            color = Color(0xFFFCA5A5),
                            lineHeight = 18.sp
                        )
                    } else {
                        entries.take(40).forEach { entry ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0B1220), RoundedCornerShape(10.dp))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = entry.relativePath,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFF1F5F9),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${entry.detectedSlot ?: "FILE"} · ${formatBytes(entry.size)}",
                                        fontSize = 10.sp,
                                        color = Color(0xFF60A5FA)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        when (entry.detectedSlot) {
                                            "BL", "AP", "CP", "CSC", "UMS", "PIT" -> {
                                                val targetSlot = entry.detectedSlot
                                                OutlinedButton(
                                                    onClick = { onAssignEntry(entry, targetSlot) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) {
                                                    Text("-> $targetSlot", fontSize = 10.sp)
                                                }
                                            }
                                            "ZIP", "APK" -> {
                                                OutlinedButton(
                                                    onClick = { onAssignEntry(entry, "TWRP") },
                                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) {
                                                    Text("TWRP", fontSize = 10.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { onAssignEntry(entry, "SIDELOAD") },
                                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) {
                                                    Text("Sideload", fontSize = 10.sp)
                                                }
                                            }
                                            "IMG" -> {
                                                OutlinedButton(
                                                    onClick = { onAssignEntry(entry, "FASTBOOT") },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) {
                                                    Text("Fastboot", fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = onPickAnotherFolder) {
                    Text(s.safBrowserPickAnotherBtn, fontSize = 11.sp)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismiss) {
                    Text(s.closeBtn, fontSize = 11.sp)
                }
            }
        )
    }

    @Composable
    private fun DownloadModeFourFileTab(
        s: UiStrings,
        slotFiles: Map<String, PickedFile>,
        onBrowseUsbFlash: () -> Unit,
        postFlashRebootMode: DownloadModeRebootMode,
        onPostFlashRebootModeChange: (DownloadModeRebootMode) -> Unit,
        verifyMd5: Boolean,
        onVerifyMd5Change: (Boolean) -> Unit,
        enhancedSpeed: Boolean,
        onEnhancedSpeedChange: (Boolean) -> Unit,
        autoRepartitionCsc: Boolean,
        onAutoRepartitionCscChange: (Boolean) -> Unit,
        eraseUserdata: Boolean,
        onEraseUserdataChange: (Boolean) -> Unit,
        tflashMode: Boolean,
        onTflashModeChange: (Boolean) -> Unit,
        repartitionMode: Boolean,
        onRepartitionModeChange: (Boolean) -> Unit,
        abSlot: DownloadModeAbSlot,
        onAbSlotChange: (DownloadModeAbSlot) -> Unit,
        customPitFile: PickedFile?,
        onPickPitFile: () -> Unit,
        onClearPitFile: () -> Unit,
        scannedPartitions: List<ScannedPartitionItem>,
        excludedPartitionKeys: Map<String, Boolean>,
        onTogglePartition: (String, Boolean) -> Unit,
        onPickSlot: (String) -> Unit,
        onToggleSlot: (String, Boolean) -> Unit,
        onClearSlot: (String) -> Unit,
        onClearAllSlots: () -> Unit,
        onReadPit: () -> Unit,
        onInspectPartitions: () -> Unit,
        onRebootDevice: () -> Unit,
        onRedownloadDevice: () -> Unit,
        onShutdownDevice: () -> Unit,
        onStartFlash: () -> Unit,
        onFlashAllUsb: () -> Unit
    ) {
        val activeSlotCount = FIRMWARE_SLOTS.count { slotFiles[it.key]?.enabled == true }
        val dlReady = activeDownloadMode != null && !isBusy
        val usbDownloadTargetsCount = attachedDeviceSummaries.count {
            it.protocol == DetectedProtocol.DOWNLOAD_MODE
        }
        var showAdvanced by remember { mutableStateOf(false) }
        val hasAbDevicePit = pitEntries.any {
            it.partitionName.endsWith("_a", ignoreCase = true) ||
                it.partitionName.endsWith("_b", ignoreCase = true)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.slotsTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (slotFiles.isNotEmpty() || customPitFile != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            OutlinedButton(
                                onClick = onClearAllSlots,
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = s.clearAllFilesBtn,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = s.clearAllFilesBtn,
                                    fontSize = 11.sp,
                                    color = Color(0xFFFCA5A5),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text(text = s.slotsDesc, fontSize = 12.sp, color = Color(0xFF94A3B8))

                    OutlinedButton(
                        onClick = onBrowseUsbFlash,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = s.usbBrowseFlashBtn,
                            fontSize = 12.sp,
                            color = Color(0xFF34D399),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FIRMWARE_SLOTS.forEach { slotMeta ->
                        val picked = slotFiles[slotMeta.key]
                        val slotTitle = when (slotMeta.key) {
                            "BL" -> s.slotBlTitle
                            "AP" -> s.slotApTitle
                            "CP" -> s.slotCpTitle
                            "CSC" -> s.slotCscTitle
                            else -> s.slotUmsTitle
                        }
                        val slotHint = when (slotMeta.key) {
                            "BL" -> s.slotBlHint
                            "AP" -> s.slotApHint
                            "CP" -> s.slotCpHint
                            "CSC" -> s.slotCscHint
                            else -> s.slotUmsHint
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0B1220), RoundedCornerShape(12.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (picked != null && picked.enabled) slotMeta.accent.copy(alpha = 0.6f) else Color(0xFF1E293B),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = picked?.enabled == true,
                                enabled = picked != null && !isBusy,
                                onCheckedChange = { checked -> onToggleSlot(slotMeta.key, checked) }
                            )

                            OutlinedButton(
                                onClick = { onPickSlot(slotMeta.key) },
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.width(62.dp)
                            ) {
                                Text(
                                    text = slotMeta.key,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = slotMeta.accent,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                if (picked != null) {
                                    Text(
                                        text = picked.name,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFFF1F5F9),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$slotTitle · ${formatBytes(picked.size)}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                } else {
                                    Text(
                                        text = slotTitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFCBD5E1)
                                    )
                                    Text(
                                        text = slotHint,
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }

                            if (picked != null && !isBusy) {
                                IconButton(onClick = { onClearSlot(slotMeta.key) }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = s.clearBtn,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 4 Post-Flash Reboot Modes
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.postFlashActionTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE2E8F0)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                DownloadModeRebootMode.REBOOT to s.rebootActionNormal,
                                DownloadModeRebootMode.REDOWNLOAD to s.rebootActionRedownload,
                                DownloadModeRebootMode.SHUTDOWN to s.rebootActionShutdown,
                                DownloadModeRebootMode.STAY to s.rebootActionStay
                            ).forEach { (mode, label) ->
                                val selected = postFlashRebootMode == mode
                                if (selected) {
                                    Button(
                                        onClick = { onPostFlashRebootModeChange(mode) },
                                        enabled = !isBusy,
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onPostFlashRebootModeChange(mode) },
                                        enabled = !isBusy,
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.verifyMd5Label,
                            fontSize = 13.sp,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = verifyMd5, onCheckedChange = onVerifyMd5Change)
                    }

                    // Expandable Advanced Options (A/B, Enhanced Speed, CSC Auto Re-Partition, Erase Userdata, TFlash, PIT)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0B1220), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .clickable { showAdvanced = !showAdvanced }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.advancedOptionsTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasAbDevicePit || eraseUserdata || tflashMode || repartitionMode || autoRepartitionCsc || enhancedSpeed) Color(0xFF60A5FA) else Color(0xFFCBD5E1),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showAdvanced) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = showAdvanced) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0B1220), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = s.abSlotTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF93C5FD)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    DownloadModeAbSlot.AUTO to s.abAutoLabel,
                                    DownloadModeAbSlot.SLOT_A to s.abSlotALabel,
                                    DownloadModeAbSlot.SLOT_B to s.abSlotBLabel,
                                    DownloadModeAbSlot.BOTH to s.abBothLabel
                                ).forEach { (slotOption, label) ->
                                    val selected = abSlot == slotOption
                                    if (selected) {
                                        Button(
                                            onClick = { onAbSlotChange(slotOption) },
                                            enabled = !isBusy,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(label, fontSize = 10.sp, maxLines = 1)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onAbSlotChange(slotOption) },
                                            enabled = !isBusy,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(label, fontSize = 10.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFF1E293B))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.enhancedSpeedLabel, fontSize = 12.sp, color = Color(0xFF34D399), fontWeight = FontWeight.SemiBold)
                                    Text(s.enhancedSpeedHint, fontSize = 10.sp, color = Color(0xFF94A3B8), lineHeight = 14.sp)
                                }
                                Switch(checked = enhancedSpeed, onCheckedChange = onEnhancedSpeedChange)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.autoRepartitionCscLabel, fontSize = 12.sp, color = Color(0xFF93C5FD), fontWeight = FontWeight.SemiBold)
                                    Text(s.autoRepartitionCscHint, fontSize = 10.sp, color = Color(0xFF94A3B8), lineHeight = 14.sp)
                                }
                                Switch(checked = autoRepartitionCsc, onCheckedChange = onAutoRepartitionCscChange)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.eraseUserdataLabel, fontSize = 12.sp, color = Color(0xFFFCA5A5), fontWeight = FontWeight.SemiBold)
                                    Text(s.eraseUserdataHint, fontSize = 10.sp, color = Color(0xFF94A3B8), lineHeight = 14.sp)
                                }
                                Switch(checked = eraseUserdata, onCheckedChange = onEraseUserdataChange)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.tflashLabel, fontSize = 12.sp, color = Color(0xFFFCD34D), fontWeight = FontWeight.SemiBold)
                                    Text(s.tflashHint, fontSize = 10.sp, color = Color(0xFF94A3B8), lineHeight = 14.sp)
                                }
                                Switch(checked = tflashMode, onCheckedChange = onTflashModeChange)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.repartitionLabel, fontSize = 12.sp, color = Color(0xFFC084FC), fontWeight = FontWeight.SemiBold)
                                    Text(s.repartitionHint, fontSize = 10.sp, color = Color(0xFF94A3B8), lineHeight = 14.sp)
                                }
                                Switch(checked = repartitionMode, onCheckedChange = onRepartitionModeChange)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onPickPitFile,
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = customPitFile?.name ?: s.pickPitBtn,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (customPitFile != null && !isBusy) {
                                    OutlinedButton(
                                        onClick = onClearPitFile,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(s.clearPitText, fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReadPit,
                            enabled = dlReady,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.readPitBtn, fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onInspectPartitions,
                            enabled = dlReady && activeSlotCount > 0,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text(s.inspectPartitionsBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Standalone power commands: Reboot / Redownload / Shutdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRebootDevice,
                            enabled = dlReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.rebootDeviceBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onRedownloadDevice,
                            enabled = dlReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.redownloadBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onShutdownDevice,
                            enabled = dlReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.shutdownBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Button(
                        onClick = onStartFlash,
                        enabled = dlReady && activeSlotCount > 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (activeSlotCount > 1) s.startFlashMultiBtn(activeSlotCount) else s.startFlashBtn,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }

                    if (usbDownloadTargetsCount >= 2) {
                        Button(
                            onClick = onFlashAllUsb,
                            enabled = !isBusy && activeSlotCount > 0,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.flashAllUsbBtn(usbDownloadTargetsCount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (multiTargetStatuses.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = s.multiTargetStatusTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF34D399)
                        )
                        multiTargetStatuses.forEach { (deviceLabel, status) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0B1220), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = deviceLabel,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFFE2E8F0),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = status,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = when {
                                        status == "PASS!" -> Color(0xFF34D399)
                                        status.startsWith("Error") -> Color(0xFFFCA5A5)
                                        else -> Color(0xFF60A5FA)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (scannedPartitions.isNotEmpty()) {
                val selectedCount = scannedPartitions.count { excludedPartitionKeys[it.key] != true }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = s.partitionsSelectedTitle(selectedCount, scannedPartitions.size),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF93C5FD)
                        )
                        scannedPartitions.forEach { part ->
                            val included = excludedPartitionKeys[part.key] != true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0B1220), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = included,
                                    enabled = !isBusy,
                                    onCheckedChange = { checked -> onTogglePartition(part.key, checked) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "[${part.slotKey}] ${part.partitionName} (#${part.partitionId})",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = if (included) Color(0xFFF1F5F9) else Color(0xFF64748B)
                                    )
                                    Text(
                                        text = "${part.memberName} · ${formatBytes(part.uncompressedSize)}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (pitEntries.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = s.pitTableTitle(pitEntries.size),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        pitEntries.take(25).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "#${entry.partitionId} ${entry.partitionName}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFFE2E8F0)
                                )
                                Text(
                                    text = entry.flashFilename.ifBlank { "-" },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFF60A5FA)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AdbFastbootTab(
        s: UiStrings,
        adbMode: String,
        adbCommand: String,
        onAdbCommandChange: (String) -> Unit,
        adbOutput: String,
        onRunAdbShell: () -> Unit,
        onAdbReboot: (String) -> Unit,
        onAdbRebootSafeMode: () -> Unit,
        recoveryZipFile: PickedFile?,
        onPickRecoveryZip: () -> Unit,
        onClearRecoveryZip: () -> Unit,
        onDirectFlashRecoveryZip: () -> Unit,
        onStartTwrpSideload: () -> Unit,
        onCancelTwrpSideload: () -> Unit,
        onWipeRecoveryCache: () -> Unit,
        adbPushFile: PickedFile?,
        adbPushRemotePath: String,
        onAdbPushRemotePathChange: (String) -> Unit,
        onPickAdbPushFile: () -> Unit,
        onClearAdbPushFile: () -> Unit,
        onSendAdbPush: () -> Unit,
        onPickAndInstallApk: () -> Unit,
        recoveryRestoreFile: PickedFile?,
        onBackupRecovery: () -> Unit,
        onPickRecoveryRestoreFile: () -> Unit,
        onClearRecoveryRestoreFile: () -> Unit,
        onRestoreRecovery: () -> Unit,
        fastbootFile: PickedFile?,
        fastbootPartition: String,
        fastbootInfo: FastbootDeviceInfo?,
        onFastbootPartitionChange: (String) -> Unit,
        onPickFastbootFile: () -> Unit,
        onClearFastbootFile: () -> Unit,
        onInspectFastbootVars: () -> Unit,
        onFastbootFlash: () -> Unit,
        onFastbootCommand: (String) -> Unit,
        onFastbootEnterEdl: () -> Unit,
        onFastbootEnterMtkPreloader: () -> Unit,
        samCscCode: String,
        onSamCscCodeChange: (String) -> Unit,
        samAtInfo: SamsungAtDeviceInfo?,
        canSwitchSamsungToAtModem: Boolean,
        onSwitchToSamsungAtModem: () -> Unit,
        onReadSamAtInfo: () -> Unit,
        onChangeSamCsc: (String) -> Unit,
        onRebootSamAt: () -> Unit,
        hostPassiveCscReport: SamsungShellCscReport,
        shellCscReport: SamsungShellCscReport?,
        shizukuReady: Boolean,
        onInspectShellCsc: () -> Unit,
        onLaunchPreconfig: () -> Unit,
        onOpenDialerCode: (String) -> Unit,
        sideloadZipFile: PickedFile?,
        onSyncRecoveryZipToSideload: (PickedFile) -> Unit,
        onDownloadMagisk: () -> Unit,
        onConvertMagiskApkToZip: () -> Unit,
        onPickSideloadZip: () -> Unit,
        onClearSideloadZip: () -> Unit,
        onStartSideload: () -> Unit
    ) {
        val adbReady = activeAdb != null && !isBusy
        val isSideloadMode = adbMode.equals("sideload", ignoreCase = true)
        val isRecoveryMode = adbMode.equals("recovery", ignoreCase = true)
        val fbReady = activeFastboot != null && !isBusy
        val samAtReady = activeAtModem != null && !isBusy
        var pendingEdlTarget by remember { mutableStateOf<String?>(null) }
        var pendingMtkPreloaderTarget by remember { mutableStateOf<String?>(null) }
        var showOtherToolsInSideload by remember(isSideloadMode) { mutableStateOf(false) }
        var sideloadAutoSynced by remember(isSideloadMode) { mutableStateOf(false) }
        var autoSyncHandledForSession by remember(isSideloadMode) { mutableStateOf(false) }

        LaunchedEffect(isSideloadMode, recoveryZipFile) {
            if (isSideloadMode && !autoSyncHandledForSession && sideloadZipFile == null && recoveryZipFile != null) {
                val lowerName = recoveryZipFile.name.lowercase(Locale.US)
                if (lowerName.endsWith(".zip") || lowerName.endsWith(".apk")) {
                    autoSyncHandledForSession = true
                    onSyncRecoveryZipToSideload(recoveryZipFile)
                    sideloadAutoSynced = true
                }
            }
        }

        LaunchedEffect(sideloadZipFile) {
            if (sideloadZipFile == null || sideloadZipFile != recoveryZipFile) {
                sideloadAutoSynced = false
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            if (isSideloadMode) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, Color(0xFFF59E0B).copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.UploadFile,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = s.sideloadReadyTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF451A03), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = s.adbModeBadge(adbMode),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFCD34D)
                            )
                        }

                        Text(
                            text = s.adbSideloadModeHint,
                            fontSize = 11.sp,
                            color = Color(0xFFFDE68A),
                            lineHeight = 16.sp
                        )

                        if (sideloadAutoSynced && sideloadZipFile != null) {
                            Text(
                                text = s.sideloadAutoSyncedNote(sideloadZipFile.name),
                                fontSize = 11.sp,
                                color = Color(0xFF34D399),
                                lineHeight = 16.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    sideloadAutoSynced = false
                                    autoSyncHandledForSession = true
                                    onPickSideloadZip()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = sideloadZipFile?.let { "${it.name} (${formatBytes(it.size)})" } ?: s.sideloadPickZip,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (sideloadZipFile != null && !isBusy) {
                                IconButton(
                                    onClick = {
                                        sideloadAutoSynced = false
                                        autoSyncHandledForSession = true
                                        onClearSideloadZip()
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = s.clearBtn,
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onStartSideload,
                            enabled = adbReady && sideloadZipFile != null,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.sideloadFlashBtn, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = onCancelTwrpSideload,
                            enabled = adbReady,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = s.twrpCancelSideloadBtn,
                                tint = Color(0xFFFCD34D),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.twrpCancelSideloadBtn,
                                fontSize = 12.sp,
                                color = Color(0xFFFCD34D),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showOtherToolsInSideload = !showOtherToolsInSideload },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (showOtherToolsInSideload) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = s.adbToolsCollapsedInSideloadTitle(showOtherToolsInSideload),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isSideloadMode || showOtherToolsInSideload) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = s.adbCardTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    if (adbMode.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (isSideloadMode) Color(0xFF451A03) else Color(0xFF0B253A),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = s.adbModeBadge(adbMode),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSideloadMode) Color(0xFFFCD34D) else Color(0xFF38BDF8)
                            )
                        }
                    }

                    if (isSideloadMode) {
                        Text(
                            text = s.adbSideloadModeHint,
                            fontSize = 11.sp,
                            color = Color(0xFFFBBF24),
                            lineHeight = 16.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onAdbReboot("") },
                            enabled = adbReady && !isSideloadMode,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.adbRestartBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onAdbReboot("recovery") },
                            enabled = adbReady && !isSideloadMode,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Recovery", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onAdbReboot("download") },
                            enabled = adbReady && !isSideloadMode,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Download", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAdbReboot("bootloader") },
                            enabled = adbReady && !isSideloadMode,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Fastboot", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { pendingEdlTarget = "adb" },
                            enabled = adbReady && !isSideloadMode,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.adbEdlBtn, fontSize = 11.sp, maxLines = 1, color = Color(0xFFFBBF24), overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onAdbRebootSafeMode,
                            enabled = adbReady && !isSideloadMode,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.adbSafeModeBtn, fontSize = 11.sp, maxLines = 1, color = Color(0xFF34D399), overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = { pendingMtkPreloaderTarget = "adb" },
                        enabled = adbReady && !isSideloadMode,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
                                "ریبوت مدیاتک به MTK Preloader / BROM"
                            } else {
                                "Reboot MediaTek to Preloader / BROM"
                            },
                            fontSize = 11.sp,
                            maxLines = 1,
                            color = Color(0xFFFBBF24),
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedTextField(
                        value = adbCommand,
                        onValueChange = onAdbCommandChange,
                        label = { Text(s.adbCmdLabel) },
                        textStyle = TextStyle(textDirection = TextDirection.Ltr),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = onRunAdbShell,
                        enabled = adbReady && !isSideloadMode && adbCommand.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.adbRunShellBtn)
                    }

                    if (adbOutput.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = adbOutput,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color(0xFF34D399)
                            )
                        }
                    }
                }
            }

            // Custom Recovery (TWRP / OrangeFox) Direct Flash & ADB File Push Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.UploadFile,
                            contentDescription = null,
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = s.twrpCardTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Text(
                        text = s.twrpCardDesc,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 17.sp
                    )

                    if (isSideloadMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF451A03).copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.twrpSideloadActiveNotice,
                                fontSize = 11.sp,
                                color = Color(0xFFFDE68A),
                                lineHeight = 16.sp
                            )
                            OutlinedButton(
                                onClick = onCancelTwrpSideload,
                                enabled = adbReady,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = s.twrpCancelSideloadBtn,
                                    tint = Color(0xFFFCD34D),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = s.twrpCancelSideloadBtn,
                                    fontSize = 12.sp,
                                    color = Color(0xFFFCD34D),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickRecoveryZip,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = recoveryZipFile?.let { "${it.name} (${formatBytes(it.size)})" } ?: s.twrpPickZipBtn,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (recoveryZipFile != null && !isBusy) {
                            IconButton(onClick = onClearRecoveryZip) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = s.clearBtn,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onDirectFlashRecoveryZip,
                        enabled = adbReady && !isSideloadMode && recoveryZipFile != null,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.twrpDirectFlashBtn, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onStartTwrpSideload,
                            enabled = adbReady && !isSideloadMode,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.twrpStartSideloadBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onWipeRecoveryCache,
                            enabled = adbReady && !isSideloadMode,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.twrpWipeCacheBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    HorizontalDivider(color = Color(0xFF1F2937))

                    Text(
                        text = s.adbPushTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF93C5FD)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickAdbPushFile,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = adbPushFile?.let { "${it.name} (${formatBytes(it.size)})" } ?: s.adbPushPickBtn,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (adbPushFile != null && !isBusy) {
                            IconButton(onClick = onClearAdbPushFile) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = s.clearBtn,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = adbPushRemotePath,
                        onValueChange = onAdbPushRemotePathChange,
                        label = { Text(s.adbPushPathLabel, fontSize = 11.sp, maxLines = 1) },
                        placeholder = {
                            Text(
                                text = "/sdcard/Download/...",
                                fontSize = 12.sp,
                                style = TextStyle(textDirection = TextDirection.Ltr)
                            )
                        },
                        textStyle = TextStyle(textDirection = TextDirection.Ltr),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = onSendAdbPush,
                        enabled = adbReady && !isSideloadMode && adbPushFile != null && adbPushRemotePath.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.adbPushSendBtn, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = onPickAndInstallApk,
                        enabled = adbReady && !isSideloadMode && !isRecoveryMode,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.adbInstallApkBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Recovery Partition Backup & Restore Card (.img)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                var pendingRecoveryRestoreConfirm by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFFA78BFA),
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = s.recoveryBackupCardTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Text(
                        text = s.recoveryBackupCardDesc,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 17.sp
                    )

                    Button(
                        onClick = onBackupRecovery,
                        enabled = adbReady && !isSideloadMode,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.recoveryBackupStartBtn, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    HorizontalDivider(color = Color(0xFF1F2937))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickRecoveryRestoreFile,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = recoveryRestoreFile?.let { "${it.name} (${formatBytes(it.size)})" }
                                    ?: s.recoveryRestorePickBtn,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (recoveryRestoreFile != null && !isBusy) {
                            IconButton(onClick = onClearRecoveryRestoreFile) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = s.clearBtn,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { pendingRecoveryRestoreConfirm = true },
                        enabled = recoveryRestoreFile != null && ((adbReady && !isSideloadMode) || fbReady),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = s.recoveryRestoreStartBtn,
                            fontSize = 12.sp,
                            color = Color(0xFFC4B5FD),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (pendingRecoveryRestoreConfirm && recoveryRestoreFile != null) {
                        val fileName = recoveryRestoreFile.name
                        AlertDialog(
                            onDismissRequest = { pendingRecoveryRestoreConfirm = false },
                            containerColor = Color(0xFF111827),
                            titleContentColor = Color.White,
                            textContentColor = Color(0xFFCBD5E1),
                            icon = {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            title = { Text(s.recoveryRestoreConfirmTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                            text = { Text(s.recoveryRestoreConfirmBody(fileName), fontSize = 12.sp, lineHeight = 19.sp) },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        pendingRecoveryRestoreConfirm = false
                                        onRestoreRecovery()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                                ) {
                                    Text(s.recoveryRestoreConfirmBtn)
                                }
                            },
                            dismissButton = {
                                OutlinedButton(onClick = { pendingRecoveryRestoreConfirm = false }) {
                                    Text(s.closeBtn)
                                }
                            }
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = s.fastbootCardTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    OutlinedTextField(
                        value = fastbootPartition,
                        onValueChange = onFastbootPartitionChange,
                        label = { Text(s.fastbootPartLabel) },
                        textStyle = TextStyle(textDirection = TextDirection.Ltr),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickFastbootFile,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = fastbootFile?.let { "${it.name} (${formatBytes(it.size)})" } ?: s.fastbootPickImg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (fastbootFile != null && !isBusy) {
                            IconButton(onClick = onClearFastbootFile) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = s.clearBtn,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        var pendingProtectedConfirm by remember { mutableStateOf(false) }

                        Button(
                            onClick = {
                                if (FastbootProtocol.isProtectedPartition(fastbootPartition)) {
                                    pendingProtectedConfirm = true
                                } else {
                                    onFastbootFlash()
                                }
                            },
                            enabled = fbReady && fastbootFile != null,
                            modifier = Modifier.weight(1.4f)
                        ) {
                            Text(s.fastbootFlashBtn)
                        }
                        OutlinedButton(
                            onClick = { onFastbootCommand("reboot") },
                            enabled = fbReady,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.fastbootRebootBtn)
                        }

                        if (pendingProtectedConfirm) {
                            val targetPart = fastbootPartition.trim().ifBlank { "boot" }
                            AlertDialog(
                                onDismissRequest = { pendingProtectedConfirm = false },
                                containerColor = Color(0xFF111827),
                                titleContentColor = Color.White,
                                textContentColor = Color(0xFFCBD5E1),
                                icon = {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(30.dp)
                                    )
                                },
                                title = { Text(s.fastbootProtectedConfirmTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                                text = { Text(s.fastbootProtectedConfirmBody(targetPart), fontSize = 12.sp, lineHeight = 19.sp) },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            pendingProtectedConfirm = false
                                            onFastbootFlash()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                                    ) {
                                        Text(s.fastbootProtectedConfirmBtn)
                                    }
                                },
                                dismissButton = {
                                    OutlinedButton(onClick = { pendingProtectedConfirm = false }) {
                                        Text(s.closeBtn)
                                    }
                                }
                            )
                        }
                    }

                    // Fastboot Inspector + Fastbootd + A/B Slot switcher (inspired by OPxFlasher)
                    if (fastbootInfo != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0B1220), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            val summary = buildList {
                                if (fastbootInfo.product.isNotBlank()) add("product=${fastbootInfo.product}")
                                if (fastbootInfo.currentSlot.isNotBlank()) add("slot=${fastbootInfo.currentSlot}")
                                if (fastbootInfo.isUserspace.isNotBlank()) add("fastbootd=${fastbootInfo.isUserspace}")
                                if (fastbootInfo.unlocked.isNotBlank()) add("unlocked=${fastbootInfo.unlocked}")
                                if (fastbootInfo.maxDownloadSize.isNotBlank()) add("max-dl=${fastbootInfo.maxDownloadSize}")
                            }.joinToString(" · ")
                            Text(
                                text = summary.ifBlank { "Fastboot connected" },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFF93C5FD),
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onInspectFastbootVars,
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text(s.fastbootInspectBtn, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onFastbootCommand("reboot-fastboot") },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.fastbootFastbootdBtn, fontSize = 10.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onFastbootCommand("set_active:a") },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(0.8f)
                        ) {
                            Text(s.fastbootSlotABtn, fontSize = 10.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onFastbootCommand("set_active:b") },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(0.8f)
                        ) {
                            Text(s.fastbootSlotBBtn, fontSize = 10.sp, maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onFastbootCommand("reboot-recovery") },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.fastbootRecoveryBtn, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onFastbootCommand("reboot-bootloader") },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.fastbootBootloaderBtn, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { pendingEdlTarget = "fastboot" },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.fastbootEdlBtn, fontSize = 10.sp, maxLines = 1, color = Color(0xFFFBBF24), overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = { pendingMtkPreloaderTarget = "fastboot" },
                        enabled = fbReady,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
                                "ریبوت مدیاتک به MTK Preloader (oem reboot-preloader)"
                            } else {
                                "Reboot MediaTek to Preloader (oem reboot-preloader)"
                            },
                            fontSize = 10.sp,
                            maxLines = 1,
                            color = Color(0xFFFBBF24),
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    pendingEdlTarget?.let { edlSource ->
                        AlertDialog(
                            onDismissRequest = { pendingEdlTarget = null },
                            containerColor = Color(0xFF111827),
                            titleContentColor = Color.White,
                            textContentColor = Color(0xFFCBD5E1),
                            icon = {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            title = { Text(s.edlConfirmTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                            text = { Text(s.edlConfirmBody, fontSize = 12.sp, lineHeight = 19.sp) },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        pendingEdlTarget = null
                                        if (edlSource == "fastboot") {
                                            onFastbootEnterEdl()
                                        } else {
                                            onAdbReboot("edl")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                                ) {
                                    Text(s.edlConfirmBtn)
                                }
                            },
                            dismissButton = {
                                OutlinedButton(onClick = { pendingEdlTarget = null }) {
                                    Text(s.closeBtn)
                                }
                            }
                        )
                    }

                    pendingMtkPreloaderTarget?.let { preloaderSource ->
                        val isRtlDialog = LocalLayoutDirection.current == LayoutDirection.Rtl
                        AlertDialog(
                            onDismissRequest = { pendingMtkPreloaderTarget = null },
                            containerColor = Color(0xFF111827),
                            titleContentColor = Color.White,
                            textContentColor = Color(0xFFCBD5E1),
                            icon = {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            title = {
                                Text(
                                    text = if (isRtlDialog) "ریبوت به MediaTek Preloader / BROM" else "Reboot to MediaTek Preloader / BROM",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            },
                            text = {
                                Text(
                                    text = if (isRtlDialog) {
                                        "گوشی مدیاتک برای فلش Scatter / Unbrick وارد پورت Preloader VCOM (0E8D:2000) می‌شود. صفحه گوشی موقتاً سیاه می‌ماند (با نگه داشتن Power 10-15 ثانیه خارج می‌شود)."
                                    } else {
                                        "Target MediaTek device will reboot into Preloader VCOM (0E8D:2000) for Scatter/Unbrick flashing. Hold Power for 10-15s to exit."
                                    },
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        pendingMtkPreloaderTarget = null
                                        if (preloaderSource == "fastboot") {
                                            onFastbootEnterMtkPreloader()
                                        } else {
                                            onAdbReboot("preloader")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                                ) {
                                    Text(if (isRtlDialog) "ورود به Preloader" else "Enter Preloader")
                                }
                            },
                            dismissButton = {
                                OutlinedButton(onClick = { pendingMtkPreloaderTarget = null }) {
                                    Text(s.closeBtn)
                                }
                            }
                        )
                    }

                    HorizontalDivider(color = Color(0xFF1F2937))

                    var pendingOemCmd by remember { mutableStateOf<String?>(null) }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.LockOpen,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = s.fastbootOemSectionTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }

                    Text(
                        text = s.fastbootOemSectionDesc,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 17.sp
                    )

                    OutlinedButton(
                        onClick = { onFastbootCommand("flashing get_unlock_ability") },
                        enabled = fbReady,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.fastbootCheckUnlockBtn, fontSize = 12.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pendingOemCmd = "flashing unlock" },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.fastbootUnlockBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { pendingOemCmd = "flashing lock" },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.fastbootLockBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pendingOemCmd = "oem unlock" },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (currentLanguage.isRtl) "oem unlock (مدیاتک / قدیمی)" else "oem unlock (MTK / Legacy)",
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { pendingOemCmd = "oem lock" },
                            enabled = fbReady,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (currentLanguage.isRtl) "oem lock (قدیمی)" else "oem lock (Legacy)",
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    pendingOemCmd?.let { cmdToRun ->
                        AlertDialog(
                            onDismissRequest = { pendingOemCmd = null },
                            title = { Text(s.fastbootOemConfirmTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                            text = {
                                Text(
                                    text = if (cmdToRun.contains("unlock", ignoreCase = true)) s.fastbootOemUnlockConfirmBody else s.fastbootOemLockConfirmBody,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        pendingOemCmd = null
                                        onFastbootCommand(cmdToRun)
                                    }
                                ) {
                                    Text(s.fastbootOemConfirmBtn)
                                }
                            },
                            dismissButton = {
                                OutlinedButton(onClick = { pendingOemCmd = null }) {
                                    Text(s.closeBtn)
                                }
                            }
                        )
                    }
                }
            }

            // Samsung Zero-Root CSC Changer Card (OTG AT Modem + Multi-CSC Presets + Shizuku/ADB Preconfig)
            SamsungZeroRootCscCard(
                s = s,
                isFa = currentLanguage.isRtl,
                isBusy = isBusy,
                samAtReady = samAtReady,
                canSwitchSamsungToAtModem = canSwitchSamsungToAtModem,
                samAtInfo = samAtInfo,
                samCscCode = samCscCode,
                onSamCscCodeChange = onSamCscCodeChange,
                onSwitchToSamsungAtModem = onSwitchToSamsungAtModem,
                onReadSamAtInfo = onReadSamAtInfo,
                onChangeSamCsc = onChangeSamCsc,
                onRebootSamAt = onRebootSamAt,
                hostPassiveReport = hostPassiveCscReport,
                shellCscReport = shellCscReport,
                shizukuReady = shizukuReady,
                adbOtgReady = adbReady && !isSideloadMode,
                onInspectShellCsc = onInspectShellCsc,
                onLaunchPreconfig = onLaunchPreconfig,
                onOpenDialerCode = onOpenDialerCode
            )

            // Magisk Root Toolkit & ADB Sideload Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = s.magiskCardTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Text(
                        text = s.magiskCardDesc,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 18.sp
                    )

                    Button(
                        onClick = onDownloadMagisk,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.magiskDownloadBtn, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = onConvertMagiskApkToZip,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Transform, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.magiskConvertBtn, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF064E3B).copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = s.magiskConvertNote,
                            fontSize = 11.sp,
                            color = Color(0xFFA7F3D0),
                            lineHeight = 16.sp
                        )
                    }

                    if (!isSideloadMode) {
                        HorizontalDivider(color = Color(0xFF1F2937))

                        Text(
                            text = s.sideloadTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF60A5FA)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    sideloadAutoSynced = false
                                    autoSyncHandledForSession = true
                                    onPickSideloadZip()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = sideloadZipFile?.let { "${it.name} (${formatBytes(it.size)})" } ?: s.sideloadPickZip,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (sideloadZipFile != null && !isBusy) {
                                IconButton(
                                    onClick = {
                                        sideloadAutoSynced = false
                                        autoSyncHandledForSession = true
                                        onClearSideloadZip()
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = s.clearBtn,
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onStartSideload,
                            enabled = adbReady && sideloadZipFile != null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.sideloadFlashBtn, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            }
        }
    }

    @Composable
    private fun GuideTab(
        s: UiStrings,
        onBridgeAction: (InAppBridgeAction) -> Unit
    ) {
        var devGuideExpanded by remember { mutableStateOf(false) }
        var fullDlGuideExpanded by remember { mutableStateOf(false) }
        var selectedDirectoryCategory by remember { mutableStateOf(RepairToolCategory.ALL) }
        var directorySearch by remember { mutableStateOf("") }
        val filteredTools = remember(selectedDirectoryCategory, directorySearch) {
            RepairToolkitCatalog.filterTools(selectedDirectoryCategory, directorySearch)
        }
        val guideListState = rememberLazyListState()

        LazyColumn(
            state = guideListState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "beginner_0_to_100") {
                BeginnerZeroToHundredSection(isRtl = currentLanguage.isRtl)
            }

            item(key = "guide_intro_1") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF2563EB).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.guide1Title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFF60A5FA)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0B1220), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = s.guide1Host,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF34D399),
                                    lineHeight = 20.sp
                                )
                                Text(
                                    text = s.guide1Target,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFBBF24),
                                    lineHeight = 20.sp
                                )
                            }
                        }
                        Text(
                            text = s.guide1Note,
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            item(key = "guide_dev_body") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = s.guideDevTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        Text(text = s.guideDevBody, fontSize = 12.sp, color = Color(0xFFCBD5E1), lineHeight = 20.sp)
                    }
                }
            }

            item(key = "guide_dev_toggle") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (devGuideExpanded) Color(0xFF10B981).copy(alpha = 0.65f) else Color(0xFF334155),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { devGuideExpanded = !devGuideExpanded }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = s.guideDevToggleTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF34D399)
                                )
                                Text(
                                    text = s.guideDevToggleSubtitle,
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFF1E293B), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (devGuideExpanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = devGuideExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = Color(0xFF1E293B))
                                Text(
                                    text = s.guideDevSteps,
                                    fontSize = 12.sp,
                                    color = Color(0xFFE2E8F0),
                                    lineHeight = 21.sp
                                )
                            }
                        }
                    }
                }
            }

            item(key = "guide_sec_2") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = s.guide2Title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        Text(text = s.guide2Body, fontSize = 12.sp, color = Color(0xFFCBD5E1), lineHeight = 20.sp)
                    }
                }
            }

            item(key = "guide_sec_3") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = s.guide3Title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        Text(text = s.guide3Body, fontSize = 12.sp, color = Color(0xFFCBD5E1), lineHeight = 20.sp)
                    }
                }
            }

            item(key = "guide_sec_4") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = s.guide4Title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        Text(text = s.guide4Body, fontSize = 12.sp, color = Color(0xFFCBD5E1), lineHeight = 20.sp)
                    }
                }
            }

            item(key = "guide_sec_5") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = s.guide5Title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF34D399)
                        )
                        Text(text = s.guide5Body, fontSize = 12.sp, color = Color(0xFFCBD5E1), lineHeight = 20.sp)
                    }
                }
            }

            item(key = "guide_no_otg") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B).copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (currentLanguage.isRtl) "گوشی‌های اندروید ۴ و بدون OTG چه کنیم؟" else "Android 4.x & No-OTG Devices Guide",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFFFCD34D)
                        )
                        Text(
                            text = if (currentLanguage.isRtl) {
                                "۱) اگر گوشیِ خراب/مقصد اندروید ۴ دارد (مثل S3/S4/Note 2): هیچ نیازی به قابلیت OTG روی آن گوشی نیست! با یک گوشیِ مبدا اندروید ۵+ و کابل OTG به راحتی ۱۰۰٪ فلش می‌شود.\n۲) اگر گوشیِ بدون OTG مبدا یا بدون کابل هستید: هات‌اسپات را روشن کرده و در تب «فلش» بخش «اتصال بی‌سیم»، گزینه ADB Wi-Fi (5555) یا NetOdin (13579) را بزنید؛ یا فایل‌ها را از تب «فلش» ← زیرتب «کتابخانه رام و ریکاوری» روی گوشی گرفته و در Flashify/ریکاوری فلش کنید."
                            } else {
                                "1) Android 4.x TARGET phones do NOT need OTG support! Flash them 100% over USB OTG from any Android 5.0+ host.\n2) Devices physically lacking USB Host hardware can use built-in Wi-Fi ADB (TCP 5555), Wireless NetOdin (13579), or self-flash files downloaded via Flash -> ROM & Recovery Lib."
                            },
                            fontSize = 12.sp,
                            color = Color(0xFFE2E8F0),
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            item(key = "guide_walkthrough") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF06B6D4).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (currentLanguage.isRtl) {
                                "راهنمای قدم‌به‌قدم کامل (مخصوص کاربران جدید: از صفر تا فلش و روت)"
                            } else {
                                "Beginner Step-by-Step Guide (From Zero to Flash & Root)"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF22D3EE)
                        )
                        Text(
                            text = if (currentLanguage.isRtl) {
                                "گام ۱ — پیدا کردن خودکار فایل‌های گوشی (کتابخانه هوشمند):\n" +
                                    "وارد تب «فلش» ← زیرتب «کتابخانه رام و ریکاوری» شوید، گزینه «جستجوی مدل» را بزنید و مدل گوشی (مثلاً SM-A546E، Poco X3 Pro یا Galaxy A13) را بنویسید. برنامه به‌صورت خودکار TWRP، OrangeFox، کاستوم رام، GApps و Magisk مناسب همان مدل را مستقیم دانلود یا لینک رسمی آن را باز می‌کند و چک‌لیست کامل را نمایش می‌دهد.\n\n" +
                                    "گام ۲ — آیا نیاز به نصب Root Checker هست؟\n" +
                                    "خیر! در بخش بالای تب «روت و کیت» و همچنین زیرتب «استوک و Unroot»، تستر کامل روت داخلی قرار دارد که Magisk/KernelSU/APatch و بکاپ‌های استوک گوشی را دقیق بررسی می‌کند.\n\n" +
                                    "گام ۳ — نصب رام استوک، Clean Unroot یا AP پچ‌شده (رام رسمی روت‌شده):\n" +
                                    "در زیرتب «استوک و Unroot» می‌توانید با ۱ لمس فایل `boot.img`/`init_boot.img` را از داخل `AP_*.tar` استخراج کرده و با Magisk پچ کنید و سپس با فایل‌های `BL + CP + CSC` (برای Clean Install) مستقیم به تب «فلش» هدایت کنید. ⚠️ هشدار: فلش AP پچ‌شده نیازمند آنلاک بودن قفل Bootloader است!"
                            } else {
                                "Step 1 — Auto-Find Files by Model:\n" +
                                    "Open Flash -> ROM & Recovery Lib, choose Search Model and type your phone model (e.g., SM-A546E, Poco X3 Pro, Pixel 7). The built-in Library resolves the exact codename and fetches Recovery, ROMs, GApps & Magisk.\n\n" +
                                    "Step 2 — Do you need a separate Root Checker app?\n" +
                                    "No! A full Root/Magisk/KernelSU/APatch & stock backup checker is built right into Root & Toolkit.\n\n" +
                                    "Step 3 — Stock ROM Clean Unroot & Patched AP Clean Install:\n" +
                                    "Use the Stock & Unroot sub-tab to extract `boot.tar` from Samsung `AP_*.tar`, patch it in Magisk, and route `BL + Patched AP + CP + CSC` directly to the Flash tab (requires Unlocked Bootloader!)."
                            },
                            fontSize = 12.sp,
                            color = Color(0xFFE2E8F0),
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            item(key = "guide_anti_frp") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF450A0A).copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (currentLanguage.isRtl) {
                                "چگونه گوشی را فلش کنیم تا قفل FRP گوگل نشود؟ (Anti-FRP)"
                            } else {
                                "How to Flash Without Triggering FRP Lock (Anti-FRP Checklist)"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFFFCA5A5)
                        )
                        Text(
                            text = if (currentLanguage.isRtl) {
                                "۱) پیش از فلش یا فرمت: وارد Settings ← Accounts شوید و تمام حساب‌های Google Account و Samsung Account را Remove کنید.\n" +
                                    "۲) در Settings ← Developer Options گزینه «OEM Unlocking» را روشن کنید (در گوشی‌های آنلاک‌شده یا هنگام فلش کلین رام، وجود قفل کارخانه بدون OEM باعث گیر افتادن روی صفحه جیمیل می‌شود).\n" +
                                    "۳) هیچ‌وقت وقتی جیمیل روی گوشی فعال است از محیط Recovery یا کلیدهای سخت‌افزاری Wipe Data / Factory Reset نزنید؛ همیشه اول از داخل خود تنظیمات سیستم ریست یا حذف اکانت کنید.\n" +
                                    "۴) هنگام برگشت به رام استوک در تب فلش یا پچ AP، چک کنید در صفحه Download Mode نوشته `FRP LOCK: OFF` باشد و سپس با CSC کامل (نه HOME_CSC) کلین اینستال کنید."
                            } else {
                                "1) Remove ALL Google & Samsung accounts in Settings -> Accounts before flashing or wiping.\n" +
                                    "2) Enable OEM Unlocking in Developer Options if supported (never wipe from Recovery while logged into Google).\n" +
                                    "3) Always verify `FRP LOCK: OFF` in Download Mode / Fastboot before flashing a Clean Install (`CSC`, not `HOME_CSC`)."
                            },
                            fontSize = 12.sp,
                            color = Color(0xFFFEE2E2),
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            item(key = "guide_full_dl_toggle") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (fullDlGuideExpanded) Color(0xFF3B82F6).copy(alpha = 0.7f) else Color(0xFF334155),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { fullDlGuideExpanded = !fullDlGuideExpanded }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = s.guideFullDlToggleTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF60A5FA)
                                )
                                Text(
                                    text = s.guideFullDlToggleSubtitle,
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFF1E293B), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (fullDlGuideExpanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = null,
                                    tint = Color(0xFF60A5FA),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = fullDlGuideExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = Color(0xFF1E293B))
                                Text(
                                    text = s.guideFullDlSections,
                                    fontSize = 12.sp,
                                    color = Color(0xFFE2E8F0),
                                    lineHeight = 21.sp
                                )
                            }
                        }
                    }
                }
            }

            repairBoxesDirectoryItems(
                isFa = currentLanguage.isRtl,
                selectedCategory = selectedDirectoryCategory,
                onSelectCategory = { selectedDirectoryCategory = it },
                toolkitSearch = directorySearch,
                onToolkitSearchChange = { directorySearch = it },
                filteredTools = filteredTools,
                onBridgeAction = onBridgeAction,
                onOpenExternalUrl = { url -> openExternalUrl(url) }
            )
        }
    }

    @Composable
    private fun LogsTab(
        s: UiStrings,
        onOpenBugReport: () -> Unit
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.logsTitle(logs.size),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onOpenBugReport,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFFFBBF24))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.bugReportBtn, fontSize = 11.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val fullText = buildString {
                                appendLine("=== OTG FlashTool Logs ($APP_VERSION_LABEL) ===")
                                appendLine(buildAutoSpecsPreview())
                                appendLine()
                                appendLine("=== Live Logs ===")
                                appendLine(logs.joinToString("\n") { it.text })
                            }
                            copyTextToClipboard("OTG FlashTool Logs", fullText, s.logsCopiedMsg)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.copyBtn, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            pendingLogs.clear()
                            logs.clear()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.clearBtn, fontSize = 11.sp)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF020617), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(items = logs, key = { it.id }) { line ->
                    Text(
                        text = line.text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }

    @Composable
    private fun BugReportDialog(
        s: UiStrings,
        autoSpecsPreview: String,
        userNote: String,
        onUserNoteChange: (String) -> Unit,
        onSendEmail: () -> Unit,
        onCopyReport: () -> Unit,
        onOpenGithubIssue: () -> Unit,
        onDismiss: () -> Unit
    ) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = {
                Icon(
                    Icons.Default.BugReport,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = s.bugReportDialogTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.bugReportAutoSpecsTitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF34D399)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp)
                    ) {
                        Text(
                            text = autoSpecsPreview,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF93C5FD),
                            lineHeight = 14.sp
                        )
                    }
                    OutlinedTextField(
                        value = userNote,
                        onValueChange = onUserNoteChange,
                        label = { Text(s.bugReportDescLabel, fontSize = 11.sp) },
                        placeholder = { Text(s.bugReportDescHint, fontSize = 11.sp) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = onCopyReport,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.bugReportCopyBtn, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenGithubIssue,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.bugReportGithubBtn, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onSendEmail,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.bugReportSendEmailBtn, fontSize = 12.sp)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismiss) {
                    Text(s.closeBtn, fontSize = 12.sp)
                }
            }
        )
    }

    @Composable
    private fun CrashRecoveryDialog(
        s: UiStrings,
        crashTrace: String,
        onCopyTrace: () -> Unit,
        onOpenBugReport: () -> Unit,
        onDismiss: () -> Unit
    ) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = s.crashDialogTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.crashDialogSubtitle,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Text(
                            text = crashTrace,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFFFCA5A5),
                            lineHeight = 14.sp
                        )
                    }
                    OutlinedButton(
                        onClick = onCopyTrace,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.crashCopyBtn, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onOpenBugReport,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.crashSendBugBtn, fontSize = 12.sp)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismiss) {
                    Text(s.closeBtn, fontSize = 12.sp)
                }
            }
        )
    }

    @Composable
    private fun SettingsAndAboutTab(
        s: UiStrings,
        selectedLanguage: AppLanguage,
        onSelectLanguage: (AppLanguage) -> Unit,
        rootStatus: RootStatusInfo,
        onToggleRootOptIn: (Boolean) -> Unit,
        onProbeRootNow: () -> Unit,
        shizukuStatus: ShizukuStatusInfo,
        onRequestOrProbeShizuku: () -> Unit,
        onOpenShizukuAppOrSite: () -> Unit,
        autoCheckUpdates: Boolean,
        onAutoCheckUpdatesChange: (Boolean) -> Unit,
        isCheckingUpdate: Boolean,
        updateCheckResult: UpdateCheckResult?,
        updateCheckError: String?,
        onCheckUpdatesNow: () -> Unit,
        driverSnapshot: DriverCoreSnapshot,
        isCheckingDriverCores: Boolean,
        updatingDriverCoreId: String?,
        downloadingDriverPkgId: String?,
        driverDownloadProgress: Float,
        driverCoreStatusNote: String?,
        driverCoreStatusError: Boolean,
        driverCoreCheckSource: String?,
        focusDriverCoresRequest: Int,
        onCheckDriverCoreUpdates: () -> Unit,
        onUpdateDriverCore: (DriverCoreState) -> Unit,
        onUpdateAllOutdatedDriverCores: () -> Unit,
        onResetDriverCores: () -> Unit,
        onDownloadDriverPcPackage: (DriverCorePcPackage) -> Unit,
        onOpenBugReport: () -> Unit,
        onShowDisclaimer: () -> Unit,
        onOpenRepo: () -> Unit,
        onOpenReleases: () -> Unit
    ) {
        val rt = remember(selectedLanguage) { rtStringsFor(selectedLanguage) }
        val settingsScrollState = rememberScrollState()
        var driverCardOffsetY by remember { mutableIntStateOf(0) }
        var lastHandledFocusReq by remember { mutableIntStateOf(0) }
        LaunchedEffect(focusDriverCoresRequest, driverCardOffsetY) {
            if (focusDriverCoresRequest > lastHandledFocusReq && driverCardOffsetY > 0) {
                lastHandledFocusReq = focusDriverCoresRequest
                settingsScrollState.animateScrollTo(driverCardOffsetY)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(settingsScrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Language Settings Card (14 World Languages Grid)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF2563EB).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = null,
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = s.settingsCardTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }
                    Text(
                        text = s.settingsLangLabel,
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.values().toList().chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { lang ->
                                    val isSel = selectedLanguage == lang
                                    if (isSel) {
                                        Button(
                                            onClick = { onSelectLanguage(lang) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("${lang.nativeName} (${lang.code.uppercase(Locale.US)})", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onSelectLanguage(lang) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("${lang.nativeName} (${lang.code.uppercase(Locale.US)})", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // App-Wide Opt-In Root Access Card (NEVER runs su automatically on startup)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (rootStatus.isGranted) Color(0xFF10B981).copy(alpha = 0.55f) else Color(0xFF334155),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = if (rootStatus.isGranted) Color(0xFF34D399) else Color(0xFFFBBF24),
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = rt.rootOptInTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = rt.rootOptInDesc,
                                    fontSize = 10.sp,
                                    color = Color(0xFF94A3B8),
                                    lineHeight = 14.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = rootStatus.optInEnabled, onCheckedChange = onToggleRootOptIn)
                    }
                    if (rootStatus.optInEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    rootStatus.isGranted -> "✅ ${rootStatus.suManager} (${rootStatus.suVersion.ifBlank { "root" }})"
                                    rootStatus.checked -> "⚠️ ${rootStatus.errorDetail.ifBlank { rt.rootDenied }}"
                                    else -> rt.rootEnabledWait
                                },
                                fontSize = 11.sp,
                                color = if (rootStatus.isGranted) Color(0xFF34D399) else Color(0xFFFCA5A5),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onProbeRootNow,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(rt.verifyRootBtn, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Shizuku / Sui Bridge Status & Opt-In Permission Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        when {
                            shizukuStatus.isRootMode -> Color(0xFF10B981).copy(alpha = 0.55f)
                            shizukuStatus.isReady -> Color(0xFF06B6D4).copy(alpha = 0.55f)
                            else -> Color(0xFF334155)
                        },
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Terminal,
                            contentDescription = null,
                            tint = if (shizukuStatus.isReady) Color(0xFF22D3EE) else Color(0xFF60A5FA),
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rt.shizukuTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Text(
                                text = rt.shizukuDesc,
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8),
                                lineHeight = 14.sp
                            )
                        }
                    }
                    val statusTxt = when {
                        !shizukuStatus.supportedSdk -> "Android 6.0+ required"
                        !shizukuStatus.binderAlive && !shizukuStatus.managerInstalled -> rt.shizukuStatusNotInstalled
                        !shizukuStatus.binderAlive -> rt.shizukuStatusNotRunning
                        !shizukuStatus.isPermissionGranted -> rt.shizukuStatusPermNeeded
                        shizukuStatus.isRootMode -> rt.shizukuStatusReadyRoot
                        else -> rt.shizukuStatusReadyAdb
                    }
                    Text(
                        text = statusTxt,
                        fontSize = 11.sp,
                        color = when {
                            shizukuStatus.isRootMode -> Color(0xFF34D399)
                            shizukuStatus.isReady -> Color(0xFF22D3EE)
                            else -> Color(0xFF94A3B8)
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRequestOrProbeShizuku,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (shizukuStatus.isReady) Color(0xFF0891B2) else Color(0xFF2563EB)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (shizukuStatus.isReady) rt.shizukuProbeBtn else rt.shizukuGrantBtn, fontSize = 11.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenShizukuAppOrSite,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(rt.shizukuDownloadBtn, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }

            // Non-Intrusive Update Checker Card (NO forced dialogs or blocking popups)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (updateCheckResult?.isUpdateAvailable == true) Color(0xFF10B981).copy(alpha = 0.65f) else Color(0xFF1E293B),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (updateCheckResult?.isUpdateAvailable == true) Icons.Default.SystemUpdate else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (updateCheckResult?.isUpdateAvailable == true) Color(0xFF34D399) else Color(0xFF60A5FA),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = s.updateCardTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.updateAutoCheckLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE2E8F0)
                            )
                            Text(
                                text = s.updateAutoCheckHint,
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8),
                                lineHeight = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = autoCheckUpdates, onCheckedChange = onAutoCheckUpdatesChange)
                    }

                    if (isCheckingUpdate) {
                        Text(
                            text = s.updateCheckingMsg,
                            fontSize = 12.sp,
                            color = Color(0xFF60A5FA)
                        )
                    } else if (updateCheckError != null) {
                        Text(
                            text = s.updateCheckFailedMsg(updateCheckError),
                            fontSize = 12.sp,
                            color = Color(0xFFFCA5A5)
                        )
                    } else if (updateCheckResult != null) {
                        if (updateCheckResult.isUpdateAvailable) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF064E3B).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = s.updateAvailableMsg(updateCheckResult.latestTag),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF34D399)
                                    )
                                    Button(
                                        onClick = { openExternalUrl(updateCheckResult.releaseUrl) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.updateOpenReleaseBtn, fontSize = 12.sp)
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = s.updateUpToDateMsg(APP_VERSION_LABEL),
                                fontSize = 12.sp,
                                color = Color(0xFF34D399),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCheckUpdatesNow,
                        enabled = !isCheckingUpdate,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.updateCheckBtn, fontSize = 12.sp)
                    }

                    Text(
                        text = s.updateMarketNote,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 16.sp
                    )
                }
            }

            // USB Driver Core Updater & Downloader Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        driverCardOffsetY = coords.positionInParent().y.toInt()
                    }
            ) {
                DriverCoreUpdaterCard(
                    isFa = selectedLanguage.isRtl,
                    snapshot = driverSnapshot,
                    isBusy = isBusy,
                    isChecking = isCheckingDriverCores,
                    updatingCoreId = updatingDriverCoreId,
                    downloadingPkgId = downloadingDriverPkgId,
                    downloadProgressFraction = driverDownloadProgress,
                    statusNote = driverCoreStatusNote,
                    statusIsError = driverCoreStatusError,
                    lastCheckSource = driverCoreCheckSource,
                    onCheckCoreUpdates = onCheckDriverCoreUpdates,
                    onUpdateCore = onUpdateDriverCore,
                    onUpdateAllOutdated = onUpdateAllOutdatedDriverCores,
                    onResetBuiltInCores = onResetDriverCores,
                    onDownloadPcPackage = onDownloadDriverPcPackage,
                    onOpenExternalUrl = { url -> openExternalUrl(url) }
                )
            }

            // About Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = s.aboutTitle, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                    Text(text = s.aboutVersionLine(APP_VERSION_LABEL), fontSize = 12.sp, color = Color(0xFF60A5FA))
                    Text(text = s.aboutDesc, fontSize = 12.sp, color = Color(0xFFCBD5E1), lineHeight = 19.sp)
                }
            }

            // Auto-Detected Host & USB Device Specs Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val specsPreview = remember(
                    attachedDeviceSummaries.size,
                    activeBinding,
                    activeAdb,
                    fastbootInfo,
                    samAtInfo,
                    lowLevelProbeResult,
                    hasUsbHostFeature,
                    selectedLanguage
                ) {
                    buildAutoSpecsPreview()
                }
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = s.hostSpecsCardTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = specsPreview,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF93C5FD),
                            lineHeight = 15.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            copyTextToClipboard("OTG FlashTool Device Specs", specsPreview, s.hostSpecsCopiedMsg)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.hostSpecsCopyBtn, fontSize = 12.sp)
                    }
                }
            }

            // Developer GitHub Repository Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = s.githubCardTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                    Text(
                        text = GITHUB_REPO_URL,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = Color(0xFF60A5FA)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenRepo,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.githubOpenRepo, fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenReleases,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.githubOpenReleases, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }

            // Social Media & Community Card + Bug Report trigger
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.socialCardTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                    Text(
                        text = s.socialCardSubtitle,
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { openExternalUrl(YOUTUBE_URL) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("YouTube", fontSize = 12.sp, maxLines = 1)
                        }
                        Button(
                            onClick = { openExternalUrl(TELEGRAM_URL) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Telegram", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { openExternalUrl(INSTAGRAM_URL) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDB2777)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Instagram", fontSize = 12.sp, maxLines = 1)
                        }
                        Button(
                            onClick = { openExternalUrl(FACEBOOK_URL) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Facebook", fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    HorizontalDivider(color = Color(0xFF1F2937))

                    Text(
                        text = s.contactEmailLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFCBD5E1)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { openEmailSupport() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = DEVELOPER_EMAIL,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                copyTextToClipboard("Developer Email", DEVELOPER_EMAIL, s.contactEmailCopied)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }

                    Button(
                        onClick = onOpenBugReport,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.bugReportDialogTitle, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Google Play Compliance Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = s.complianceCardTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                    Text(text = s.complianceBody, fontSize = 12.sp, color = Color(0xFFCBD5E1), lineHeight = 20.sp)
                    OutlinedButton(
                        onClick = onShowDisclaimer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.showDisclaimerAgain, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "%.1f KB".format(Locale.US, kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return "%.1f MB".format(Locale.US, mb)
        return "%.2f GB".format(Locale.US, mb / 1024.0)
    }
}
