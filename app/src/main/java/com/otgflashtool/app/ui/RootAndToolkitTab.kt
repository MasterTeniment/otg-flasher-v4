package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.i18n.AppLanguage
import com.otgflashtool.app.i18n.rtStringsFor
import com.otgflashtool.app.protocol.BrandFirmwareStep
import com.otgflashtool.app.protocol.BrandFlashProfile
import com.otgflashtool.app.protocol.BrandPackageInspectResult
import com.otgflashtool.app.protocol.BrandPackageStepType
import com.otgflashtool.app.protocol.HuaweiFastbootDeviceInfo
import com.otgflashtool.app.protocol.HuaweiHonorProtocol
import com.otgflashtool.app.protocol.HuaweiUpdatePartitionEntry
import com.otgflashtool.app.protocol.LowLevelChipsetProbeResult
import com.otgflashtool.app.root.MultiFlashQueueItem
import com.otgflashtool.app.root.MultiFlashTargetMode
import com.otgflashtool.app.root.PostQueueRebootAction
import com.otgflashtool.app.root.QueueItemType
import com.otgflashtool.app.root.RootStatusInfo
import com.otgflashtool.app.shizuku.ShizukuStatusInfo
import com.otgflashtool.app.tools.AppOperationMode
import com.otgflashtool.app.tools.BootloopDiagnosisResult
import com.otgflashtool.app.tools.CustomRomRecoveryEngine
import com.otgflashtool.app.tools.DeviceProfileSource
import com.otgflashtool.app.tools.DeviceSpecProfile
import com.otgflashtool.app.tools.DiscoveredPeer
import com.otgflashtool.app.tools.DownloadableArtifact
import com.otgflashtool.app.tools.DownloadedLibraryItem
import com.otgflashtool.app.tools.ExtractedBootTarResult
import com.otgflashtool.app.tools.FileChecksumReport
import com.otgflashtool.app.tools.FirmwareLibraryEngine
import com.otgflashtool.app.tools.HostRootRestoreProbe
import com.otgflashtool.app.tools.HybridCapabilitySnapshot
import com.otgflashtool.app.tools.HybridPowerTarget
import com.otgflashtool.app.tools.HybridTargetScope
import com.otgflashtool.app.tools.InAppBridgeAction
import com.otgflashtool.app.tools.InstalledPackageItem
import com.otgflashtool.app.tools.KnoxDiagnosticReport
import com.otgflashtool.app.tools.LibraryArtifactCategory
import com.otgflashtool.app.tools.MagiskModuleEntry
import com.otgflashtool.app.tools.MtkScatterPartition
import com.otgflashtool.app.tools.OnlineAvailabilityResult
import com.otgflashtool.app.tools.ParsedPackageReport
import com.otgflashtool.app.tools.PayloadInspectResult
import com.otgflashtool.app.tools.PayloadPartitionInfo
import com.otgflashtool.app.tools.PeerDeviceInfo
import com.otgflashtool.app.tools.PeerReceivedFile
import com.otgflashtool.app.tools.PeerRemoteRebootTarget
import com.otgflashtool.app.tools.RawProgramStep
import com.otgflashtool.app.tools.RepairToolCategory
import com.otgflashtool.app.tools.RepairToolkitCatalog
import com.otgflashtool.app.tools.StockPackageInspectSummary
import com.otgflashtool.app.tools.TerminalMacro
import com.otgflashtool.app.tools.TerminalSessionState
import com.otgflashtool.app.tools.TerminalTransportMode
import com.otgflashtool.app.tools.UnisocPacEntry
import com.otgflashtool.app.tools.VitalBackupSummary
import java.util.Locale

@Composable
fun RootAndToolkitTab(
    appLang: AppLanguage,
    isBusy: Boolean,
    // Root Opt-In state
    rootStatus: RootStatusInfo,
    onToggleRootOptIn: (Boolean) -> Unit,
    onProbeRootNow: () -> Unit,
    onResetHostUsbWithRoot: () -> Unit,
    onBackupHostPartitions: () -> Unit,
    // Shizuku / Sui Bridge state
    shizukuStatus: ShizukuStatusInfo,
    shizukuShellOutput: String,
    onRequestOrProbeShizuku: () -> Unit,
    onInspectUsbWithShizuku: () -> Unit,
    onRunShizukuShell: (String) -> Unit,
    onOpenShizukuAppOrSite: () -> Unit,
    // Multi-file Flashify Queue
    queueTargetMode: MultiFlashTargetMode,
    onQueueTargetModeChange: (MultiFlashTargetMode) -> Unit,
    queueItems: List<MultiFlashQueueItem>,
    onPickQueueFilesReplace: () -> Unit,
    onPickQueueFilesAppend: () -> Unit,
    onClearQueue: () -> Unit,
    onToggleQueueItem: (String, Boolean) -> Unit,
    onCycleQueueItemType: (String) -> Unit,
    onMoveQueueItem: (String, Int) -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    queueBackupBeforeFlash: Boolean,
    onQueueBackupBeforeFlashChange: (Boolean) -> Unit,
    queueWipeCacheAfterZips: Boolean,
    onQueueWipeCacheChange: (Boolean) -> Unit,
    queuePostReboot: PostQueueRebootAction,
    onQueuePostRebootChange: (PostQueueRebootAction) -> Unit,
    targetAdbReady: Boolean,
    targetFastbootReady: Boolean,
    targetModeLabel: String,
    onExecuteQueueOnHostRoot: () -> Unit,
    onExecuteQueueOnTargetOtg: () -> Unit,
    // Smart Device Spec & Recovery / Custom ROM Library & Auto-Downloader
    hostSpecProfile: DeviceSpecProfile,
    usbTargetSpecProfile: DeviceSpecProfile?,
    onlineCheckResult: OnlineAvailabilityResult?,
    isCheckingOnlineAvail: Boolean,
    libraryArtifacts: List<DownloadableArtifact>,
    isFetchingLibrary: Boolean,
    downloadedLibraryItems: List<DownloadedLibraryItem>,
    onCheckOnlineAvailability: (String) -> Unit,
    onFetchLibraryArtifacts: (DeviceSpecProfile) -> Unit,
    onDownloadLibraryArtifact: (DownloadableArtifact, String) -> Unit,
    onAddDownloadedToQueue: (DownloadedLibraryItem) -> Unit,
    onRemoveDownloadedItem: (String) -> Unit,
    onOpenWirelessNoOtgTab: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    // Multi-Brand Universal Fastboot + Low-Level OTG Chipset Probes
    selectedBrandProfile: BrandFlashProfile,
    onSelectBrandProfile: (BrandFlashProfile) -> Unit,
    lowLevelProbeResult: LowLevelChipsetProbeResult?,
    fastbootAllVars: List<Pair<String, String>>,
    onReadFastbootAllVars: () -> Unit,
    brandPackageResult: BrandPackageInspectResult?,
    brandPackageSteps: List<BrandFirmwareStep>,
    onPickBrandPackage: () -> Unit,
    onClearBrandPackage: () -> Unit,
    onToggleBrandPackageStep: (String, Boolean) -> Unit,
    onFlashBrandPackage: () -> Unit,
    onRunBrandOemCommand: (String) -> Unit,
    // Huawei & Honor
    huaweiFbInfo: HuaweiFastbootDeviceInfo?,
    huaweiUpdateEntries: List<HuaweiUpdatePartitionEntry>,
    huaweiUpdateFileName: String,
    onReadHuaweiFastbootInfo: () -> Unit,
    onSendHuaweiUnlockCode: (String, Boolean) -> Unit,
    onPickHuaweiUpdateApp: () -> Unit,
    onExtractHuaweiEntry: (HuaweiUpdatePartitionEntry) -> Unit,
    onSendHuaweiEntryToFastboot: (HuaweiUpdatePartitionEntry) -> Unit,
    onHuaweiAdbShortcut: (String) -> Unit,
    // Sub-tab selection
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    // Termux-Style Terminal Emulator + Quick Macros
    terminalSessions: List<TerminalSessionState>,
    activeTerminalSessionId: String,
    terminalMacros: List<TerminalMacro>,
    onSelectTerminalSession: (String) -> Unit,
    onCreateTerminalSession: () -> Unit,
    onCloseTerminalSession: (String) -> Unit,
    onChangeTerminalMode: (String, TerminalTransportMode) -> Unit,
    onRunTerminalCommand: (String, String) -> Unit,
    onClearTerminalSession: (String) -> Unit,
    onCancelTerminalSession: (String) -> Unit,
    onRunTerminalMacro: (String, TerminalMacro) -> Unit,
    onSaveTerminalMacro: (String, String, TerminalTransportMode) -> Unit,
    onDeleteTerminalMacro: (String) -> Unit,
    // Unified Hybrid Custom Recovery Suite
    hybridScope: HybridTargetScope,
    onHybridScopeChange: (HybridTargetScope) -> Unit,
    hybridSnapshot: HybridCapabilitySnapshot,
    hybridPartitions: List<String>,
    hybridMountReport: String,
    hybridMagiskModules: List<MagiskModuleEntry>,
    onProbeHybridCapabilities: () -> Unit,
    onHybridInstallApk: () -> Unit,
    onHybridPatchFlashVbmeta: () -> Unit,
    onHybridWipeAppCaches: () -> Unit,
    onHybridWipeCacheDalvik: () -> Unit,
    onHybridWipeDataReset: () -> Unit,
    onHybridLoadPartitions: () -> Unit,
    onHybridBackupPartitions: (List<String>) -> Unit,
    onHybridBackupUserApks: () -> Unit,
    onHybridInspectMounts: () -> Unit,
    onHybridSwitchSlot: (String) -> Unit,
    onHybridLoadMagiskModules: () -> Unit,
    onHybridToggleMagiskModule: (String, Boolean) -> Unit,
    onHybridDisableAllModules: () -> Unit,
    onHybridFixSelinux: () -> Unit,
    onHybridRescueLockscreen: () -> Unit,
    onHybridExecutePower: (HybridPowerTarget) -> Unit,
    // Pro Repair Toolkit (Payload.bin, Anti-IMEI, EDL/MTK, Split APK/Debloat, Knox 0x0, Diagnostics)
    proTargetOtg: Boolean,
    onProTargetOtgChange: (Boolean) -> Unit,
    knoxReport: KnoxDiagnosticReport?,
    onInspectKnox: () -> Unit,
    onApplyKnoxSpoof: (Boolean) -> Unit,
    onRevertKnoxSpoof: () -> Unit,
    payloadResult: PayloadInspectResult?,
    onPickPayloadSource: () -> Unit,
    onExtractPayloadPartition: (PayloadPartitionInfo) -> Unit,
    vitalBackupSummary: VitalBackupSummary?,
    onRunVitalBackup: () -> Unit,
    edlStorageReport: String,
    edlRawSteps: List<RawProgramStep>,
    mtkScatterParts: List<MtkScatterPartition>,
    onUploadFirehose: () -> Unit,
    onProbeFirehoseStorage: (String) -> Unit,
    onPickRawProgramXml: () -> Unit,
    onSyncMtkBrom: () -> Unit,
    onRebootMtkPreloader: () -> Unit,
    onPickMtkScatter: () -> Unit,
    debloatPackages: List<InstalledPackageItem>,
    onInstallSplitBundle: () -> Unit,
    onScanPackages: (Boolean, String) -> Unit,
    onDebloatPackage: (String) -> Unit,
    onRestorePackage: (String) -> Unit,
    bootloopDiagnosis: BootloopDiagnosisResult?,
    shopDiagReport: String,
    onRunBootloopAnalyzer: () -> Unit,
    onRunShopDiagnostics: () -> Unit,
    // Dual-Mode Standalone + App-to-App Peer Link
    peerOperationMode: AppOperationMode,
    onPeerOperationModeChange: (AppOperationMode) -> Unit,
    peerListenerActive: Boolean,
    peerListenerPort: Int,
    peerListenerPin: String,
    peerLocalIpList: List<String>,
    peerAllowRemoteControl: Boolean,
    onPeerAllowRemoteControlChange: (Boolean) -> Unit,
    onPeerRegeneratePin: () -> Unit,
    onPeerToggleListener: () -> Unit,
    peerReceivedFiles: List<PeerReceivedFile>,
    peerDiscoveredPeers: List<DiscoveredPeer>,
    peerIsScanning: Boolean,
    onPeerScanPeers: () -> Unit,
    peerHostInput: String,
    onPeerHostInputChange: (String) -> Unit,
    peerPortInput: String,
    onPeerPortInputChange: (String) -> Unit,
    peerPinInput: String,
    onPeerPinInputChange: (String) -> Unit,
    peerConnectedInfo: PeerDeviceInfo?,
    onPeerConnect: () -> Unit,
    onPeerDisconnect: () -> Unit,
    onPeerLoadCodenameInLibrary: (PeerDeviceInfo) -> Unit,
    onPeerPickAndSendFile: () -> Unit,
    onPeerSendEnabledQueue: () -> Unit,
    onPeerSendRemoteReboot: (PeerRemoteRebootTarget) -> Unit,
    peerShellOutput: String,
    onPeerSendRemoteShell: (String) -> Unit,
    onPeerExportSelfApk: () -> Unit,
    onPeerInstallSelfViaOtgAdb: () -> Unit,
    // Multi-App OTG Monitor, Screen Mirror, Live Logcat, .ftf/.pac/AnyKernel3 Parsers & Checksums
    otgScreenshotBytes: ByteArray?,
    otgTelemetryText: String,
    onCaptureOtgScreenAndTelemetry: () -> Unit,
    onSaveOtgScreenshot: () -> Unit,
    onSendOtgRemoteInput: (String) -> Unit,
    otgLogcatText: String,
    otgLogcatPriority: String,
    onOtgLogcatPriorityChange: (String) -> Unit,
    otgLogcatFilter: String,
    onOtgLogcatFilterChange: (String) -> Unit,
    onRefreshOtgLogcat: () -> Unit,
    onClearOtgLogcat: () -> Unit,
    onExportOtgLogcat: () -> Unit,
    parsedPackageReport: ParsedPackageReport?,
    onPickFirmwareOrKernelPackage: () -> Unit,
    onExtractPacEntry: (UnisocPacEntry) -> Unit,
    fileChecksumReport: FileChecksumReport?,
    onPickFileForChecksum: () -> Unit,
    usbDescriptorReport: String,
    onInspectAttachedUsbDescriptors: () -> Unit,
    // Stock ROM Restore, Clean Unroot & Patched AP Clean Install
    hostUnrootProbe: HostRootRestoreProbe?,
    onProbeHostUnrootAndBackups: () -> Unit,
    stockBlSlot: StockSlotSummary?,
    stockOfficialApSlot: StockSlotSummary?,
    stockPatchedApSlot: StockSlotSummary?,
    stockCpSlot: StockSlotSummary?,
    stockCscSlot: StockSlotSummary?,
    stockOfficialApInspect: StockPackageInspectSummary?,
    stockPatchedApInspect: StockPackageInspectSummary?,
    extractedBootTarResult: ExtractedBootTarResult?,
    onPickStockSlotFile: (String) -> Unit,
    onClearStockSlotFile: (String) -> Unit,
    onExtractBootTarFromAp: () -> Unit,
    onLaunchRootManagerApp: () -> Unit,
    onRouteStockPackageToFlashTab: (Boolean) -> Unit,
    selfRestoreBootSlot: StockSlotSummary?,
    selfRestoreRomZipSlot: StockSlotSummary?,
    selfRestoreMagiskZipSlot: StockSlotSummary?,
    onPickSelfRestoreFile: (String) -> Unit,
    onClearSelfRestoreFile: (String) -> Unit,
    onExecuteCleanSelfRestore: (String, Boolean, Boolean, Boolean, Boolean) -> Unit,
    // Bridge back to main tabs
    onBridgeAction: (InAppBridgeAction) -> Unit,
    formatBytes: (Long) -> String
) {
    var showHostQueueConfirm by remember { mutableStateOf(false) }
    var shizukuCmd by remember { mutableStateOf("dumpsys usb | head -n 20") }
    var showShizukuShell by remember { mutableStateOf(false) }
    val rt = remember(appLang) { rtStringsFor(appLang) }
    val isFa = appLang.isRtl
    val hasHostPrivilegedRoot = rootStatus.isGranted || shizukuStatus.isRootMode

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1) Opt-In Root Access Controller Card (Strictly OFF by default; never requests su on startup)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    if (rootStatus.isGranted) Color(0xFF10B981).copy(alpha = 0.65f)
                    else Color(0xFFF59E0B).copy(alpha = 0.45f),
                    RoundedCornerShape(16.dp)
                )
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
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
                    Switch(
                        checked = rootStatus.optInEnabled,
                        onCheckedChange = onToggleRootOptIn
                    )
                }

                Text(
                    text = if (isFa) {
                        "✓ بررسی کامل روت (Root Checker داخلی) همین‌جا فعال است — نیازی به نصب برنامه Root Checker جداگانه نیست."
                    } else {
                        "✓ Built-in Root Checker included — no separate Root Checker APK is needed."
                    },
                    fontSize = 10.sp,
                    color = Color(0xFF34D399)
                )

                if (rootStatus.optInEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        val statusLine = when {
                            rootStatus.isGranted -> {
                                val slotTxt = rootStatus.activeSlot.ifBlank { "A-only" }
                                "${rootStatus.suManager} (${rootStatus.suVersion}) ✅ · Slot=$slotTxt · SELinux=${rootStatus.selinuxMode}"
                            }
                            rootStatus.checked -> {
                                val err = rootStatus.errorDetail.ifBlank { rt.rootDenied }
                                "⚠️ $err"
                            }
                            else -> rt.rootEnabledWait
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = statusLine,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = if (rootStatus.isGranted) Color(0xFF34D399) else Color(0xFFFCD34D)
                            )
                            if (rootStatus.isGranted) {
                                val parts = buildList {
                                    if (rootStatus.bootBlockPath.isNotBlank()) add("boot")
                                    if (rootStatus.initBootBlockPath.isNotBlank()) add("init_boot")
                                    if (rootStatus.recoveryBlockPath.isNotBlank()) add("recovery")
                                    if (rootStatus.vendorBootBlockPath.isNotBlank()) add("vendor_boot")
                                }.joinToString(", ")
                                Text(
                                    text = "Partitions: ${parts.ifBlank { "auto" }} · adbBin=${rootStatus.hostHasAdbBin} · fbBin=${rootStatus.hostHasFastbootBin}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = Color(0xFF93C5FD)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onProbeRootNow,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = rt.verifyRootBtn,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onResetHostUsbWithRoot,
                            enabled = !isBusy && hasHostPrivilegedRoot,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = rt.rootUsbResetBtn,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 1.5) Shizuku / Sui Bridge Card (Works in Root uid=0 OR non-root ADB Shell uid=2000; strictly opt-in)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    when {
                        shizukuStatus.isRootMode -> Color(0xFF10B981).copy(alpha = 0.65f)
                        shizukuStatus.isReady -> Color(0xFF06B6D4).copy(alpha = 0.65f)
                        else -> Color(0xFF3B82F6).copy(alpha = 0.4f)
                    },
                    RoundedCornerShape(16.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Terminal,
                        contentDescription = null,
                        tint = when {
                            shizukuStatus.isRootMode -> Color(0xFF34D399)
                            shizukuStatus.isReady -> Color(0xFF22D3EE)
                            else -> Color(0xFF60A5FA)
                        },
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    val shizukuLine = when {
                        !shizukuStatus.supportedSdk -> "Android 6.0+ (API 23+) required for Shizuku"
                        !shizukuStatus.binderAlive && !shizukuStatus.managerInstalled -> rt.shizukuStatusNotInstalled
                        !shizukuStatus.binderAlive -> rt.shizukuStatusNotRunning
                        !shizukuStatus.isPermissionGranted -> rt.shizukuStatusPermNeeded
                        shizukuStatus.isRootMode -> rt.shizukuStatusReadyRoot
                        else -> rt.shizukuStatusReadyAdb
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = shizukuLine,
                            fontSize = 11.sp,
                            color = when {
                                shizukuStatus.isRootMode -> Color(0xFF34D399)
                                shizukuStatus.isReady -> Color(0xFF22D3EE)
                                shizukuStatus.binderAlive -> Color(0xFFFCD34D)
                                else -> Color(0xFF94A3B8)
                            },
                            lineHeight = 15.sp
                        )
                        if (shizukuStatus.isReady) {
                            Text(
                                text = "uid=${shizukuStatus.serverUid} · v${shizukuStatus.serverVersion} · bound=${shizukuStatus.serviceBound} · slot=${shizukuStatus.activeSlot.ifBlank { "A-only" }} · SE=${shizukuStatus.selinuxMode.ifBlank { "?" }}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFF93C5FD)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRequestOrProbeShizuku,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (shizukuStatus.isReady) Color(0xFF0891B2) else Color(0xFF2563EB)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (shizukuStatus.isReady) rt.shizukuProbeBtn else rt.shizukuGrantBtn,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (shizukuStatus.isReady) {
                        OutlinedButton(
                            onClick = onInspectUsbWithShizuku,
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = rt.shizukuInspectUsbBtn,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenShizukuAppOrSite,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = rt.shizukuDownloadBtn,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (shizukuStatus.isReady) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showShizukuShell = !showShizukuShell },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(rt.shizukuShellLabel, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (shizukuStatus.isRootMode) {
                            OutlinedButton(
                                onClick = onResetHostUsbWithRoot,
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(rt.rootUsbResetBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    if (showShizukuShell) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "id",
                                    "dumpsys usb | head -n 20",
                                    "getprop ro.boot.slot_suffix",
                                    "ls -l /dev/bus/usb/*/*"
                                ).forEach { preset ->
                                    OutlinedButton(
                                        onClick = { shizukuCmd = preset },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(preset, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = shizukuCmd,
                                onValueChange = { shizukuCmd = it },
                                label = { Text(rt.shizukuShellLabel, fontSize = 11.sp) },
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onRunShizukuShell(shizukuCmd) },
                                enabled = !isBusy && shizukuCmd.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(rt.shizukuRunShellBtn, fontSize = 12.sp)
                            }
                            if (shizukuShellOutput.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = shizukuShellOutput,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = Color(0xFFA5F3FC),
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2) Sub-section Navigation Bar inside Root & Toolkit Tab (horizontally scrollable)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SubSectionButton(
                selected = selectedSubTab == 0,
                label = rt.subTabTerminal,
                onClick = { onSelectSubTab(0) }
            )
            SubSectionButton(
                selected = selectedSubTab == 1,
                label = rt.subTabHybridRecovery,
                onClick = { onSelectSubTab(1) }
            )
            SubSectionButton(
                selected = selectedSubTab == 2,
                label = rt.subTabProSuite,
                onClick = { onSelectSubTab(2) }
            )
            SubSectionButton(
                selected = selectedSubTab == 3,
                label = rt.subTabQueue,
                onClick = { onSelectSubTab(3) }
            )
            SubSectionButton(
                selected = selectedSubTab == 4,
                label = rt.subTabRecRom,
                onClick = { onSelectSubTab(4) }
            )
            SubSectionButton(
                selected = selectedSubTab == 5,
                label = rt.subTabHuaweiBoxes,
                onClick = { onSelectSubTab(5) }
            )
            SubSectionButton(
                selected = selectedSubTab == 6,
                label = rt.subTabPeerLink,
                onClick = { onSelectSubTab(6) }
            )
            SubSectionButton(
                selected = selectedSubTab == 7,
                label = rt.subTabMonitorParsers,
                onClick = { onSelectSubTab(7) }
            )
            SubSectionButton(
                selected = selectedSubTab == 8,
                label = rt.subTabStockRestore,
                onClick = { onSelectSubTab(8) }
            )
        }

        when (selectedSubTab) {
            0 -> TerminalEmulatorSection(
                isFa = isFa,
                sessions = terminalSessions,
                activeSessionId = activeTerminalSessionId,
                targetAdbReady = targetAdbReady,
                hasHostRoot = hasHostPrivilegedRoot,
                shizukuReady = shizukuStatus.isReady,
                macros = terminalMacros,
                onSelectSession = onSelectTerminalSession,
                onCreateSession = onCreateTerminalSession,
                onCloseSession = onCloseTerminalSession,
                onChangeSessionMode = onChangeTerminalMode,
                onRunCommand = onRunTerminalCommand,
                onClearSession = onClearTerminalSession,
                onCancelSession = onCancelTerminalSession,
                onRunMacro = onRunTerminalMacro,
                onSaveMacro = onSaveTerminalMacro,
                onDeleteMacro = onDeleteTerminalMacro
            )

            1 -> HybridRecoverySection(
                isFa = isFa,
                isBusy = isBusy,
                scope = hybridScope,
                onScopeChange = onHybridScopeChange,
                snapshot = hybridSnapshot,
                discoveredPartitions = hybridPartitions,
                mountReport = hybridMountReport,
                magiskModules = hybridMagiskModules,
                onProbeCapabilities = onProbeHybridCapabilities,
                onInstallApkHybrid = onHybridInstallApk,
                onPatchAndFlashVbmeta = onHybridPatchFlashVbmeta,
                onOpenQueueTab = { onSelectSubTab(3) },
                onOpenAdbFastbootTab = { onBridgeAction(InAppBridgeAction.OPEN_ADB_FASTBOOT) },
                onOpenTerminalTab = { onSelectSubTab(0) },
                onWipeAppCachesNoRoot = onHybridWipeAppCaches,
                onWipeCacheAndDalvik = onHybridWipeCacheDalvik,
                onWipeDataFactoryReset = onHybridWipeDataReset,
                onLoadPartitions = onHybridLoadPartitions,
                onBackupPartitions = onHybridBackupPartitions,
                onBackupUserApksNoRoot = onHybridBackupUserApks,
                onInspectMountsAndSlots = onHybridInspectMounts,
                onSwitchAbSlot = onHybridSwitchSlot,
                onLoadMagiskModules = onHybridLoadMagiskModules,
                onToggleMagiskModule = onHybridToggleMagiskModule,
                onDisableAllModules = onHybridDisableAllModules,
                onFixSelinuxContexts = onHybridFixSelinux,
                onRescueLockscreenDb = onHybridRescueLockscreen,
                onExecutePowerAction = onHybridExecutePower
            )

            2 -> ProToolkitSection(
                isFa = isFa,
                isBusy = isBusy,
                onTargetOtg = proTargetOtg,
                onTargetOtgChange = onProTargetOtgChange,
                knoxReport = knoxReport,
                onInspectKnox = onInspectKnox,
                onApplyKnoxSpoof = onApplyKnoxSpoof,
                onRevertKnoxSpoof = onRevertKnoxSpoof,
                payloadResult = payloadResult,
                onPickPayloadSource = onPickPayloadSource,
                onExtractPayloadPartition = onExtractPayloadPartition,
                vitalBackupSummary = vitalBackupSummary,
                onRunVitalBackup = onRunVitalBackup,
                lowLevelProbe = lowLevelProbeResult,
                edlStorageReport = edlStorageReport,
                edlRawSteps = edlRawSteps,
                mtkScatterParts = mtkScatterParts,
                onUploadFirehose = onUploadFirehose,
                onProbeFirehoseStorage = onProbeFirehoseStorage,
                onPickRawProgramXml = onPickRawProgramXml,
                onSyncMtkBrom = onSyncMtkBrom,
                onRebootMtkPreloader = onRebootMtkPreloader,
                onPickMtkScatter = onPickMtkScatter,
                debloatPackages = debloatPackages,
                onInstallSplitBundle = onInstallSplitBundle,
                onScanPackages = onScanPackages,
                onDebloatPackage = onDebloatPackage,
                onRestorePackage = onRestorePackage,
                bootloopDiagnosis = bootloopDiagnosis,
                shopDiagReport = shopDiagReport,
                onRunBootloopAnalyzer = onRunBootloopAnalyzer,
                onRunShopDiagnostics = onRunShopDiagnostics,
                formatBytes = formatBytes
            )

            3 -> FlashifyMultiQueueSection(
                rt = rt,
                isFa = isFa,
                isBusy = isBusy,
                hasHostPrivilegedRoot = hasHostPrivilegedRoot,
                queueTargetMode = queueTargetMode,
                onQueueTargetModeChange = onQueueTargetModeChange,
                queueItems = queueItems,
                onPickQueueFilesReplace = onPickQueueFilesReplace,
                onPickQueueFilesAppend = onPickQueueFilesAppend,
                onClearQueue = onClearQueue,
                onToggleQueueItem = onToggleQueueItem,
                onCycleQueueItemType = onCycleQueueItemType,
                onMoveQueueItem = onMoveQueueItem,
                onRemoveQueueItem = onRemoveQueueItem,
                queueBackupBeforeFlash = queueBackupBeforeFlash,
                onQueueBackupBeforeFlashChange = onQueueBackupBeforeFlashChange,
                queueWipeCacheAfterZips = queueWipeCacheAfterZips,
                onQueueWipeCacheChange = onQueueWipeCacheChange,
                queuePostReboot = queuePostReboot,
                onQueuePostRebootChange = onQueuePostRebootChange,
                targetAdbReady = targetAdbReady,
                targetFastbootReady = targetFastbootReady,
                targetModeLabel = targetModeLabel,
                onRequestHostFlashConfirm = { showHostQueueConfirm = true },
                onExecuteQueueOnTargetOtg = onExecuteQueueOnTargetOtg,
                onBackupHostPartitions = onBackupHostPartitions,
                formatBytes = formatBytes
            )

            4 -> RecoveryAndRomFinderSection(
                isFa = isFa,
                isBusy = isBusy,
                hostProfile = hostSpecProfile,
                usbTargetProfile = usbTargetSpecProfile,
                onlineCheckResult = onlineCheckResult,
                isCheckingOnline = isCheckingOnlineAvail,
                libraryArtifacts = libraryArtifacts,
                isFetchingLibrary = isFetchingLibrary,
                downloadedLibraryItems = downloadedLibraryItems,
                onCheckOnline = onCheckOnlineAvailability,
                onFetchLibraryArtifacts = onFetchLibraryArtifacts,
                onDownloadLibraryArtifact = onDownloadLibraryArtifact,
                onAddDownloadedToQueue = onAddDownloadedToQueue,
                onRemoveDownloadedItem = onRemoveDownloadedItem,
                onOpenWirelessNoOtgTab = onOpenWirelessNoOtgTab,
                onOpenExternalUrl = onOpenExternalUrl,
                formatBytes = formatBytes
            )

            5 -> {
                MultiBrandFlasherCard(
                    isFa = isFa,
                    isBusy = isBusy,
                    targetFastbootReady = targetFastbootReady,
                    selectedBrand = selectedBrandProfile,
                    onSelectBrand = onSelectBrandProfile,
                    lowLevelProbe = lowLevelProbeResult,
                    fastbootAllVars = fastbootAllVars,
                    onReadFastbootAllVars = onReadFastbootAllVars,
                    packageResult = brandPackageResult,
                    packageSteps = brandPackageSteps,
                    onPickPackage = onPickBrandPackage,
                    onClearPackage = onClearBrandPackage,
                    onToggleStep = onToggleBrandPackageStep,
                    onFlashPackage = onFlashBrandPackage,
                    onRunOemCommand = onRunBrandOemCommand,
                    formatBytes = formatBytes
                )

                HuaweiAndToolkitSection(
                    isFa = isFa,
                    isBusy = isBusy,
                    targetFastbootReady = targetFastbootReady,
                    targetAdbReady = targetAdbReady,
                    huaweiFbInfo = huaweiFbInfo,
                    huaweiUpdateEntries = huaweiUpdateEntries,
                    huaweiUpdateFileName = huaweiUpdateFileName,
                    onReadHuaweiFastbootInfo = onReadHuaweiFastbootInfo,
                    onSendHuaweiUnlockCode = onSendHuaweiUnlockCode,
                    onPickHuaweiUpdateApp = onPickHuaweiUpdateApp,
                    onExtractHuaweiEntry = onExtractHuaweiEntry,
                    onSendHuaweiEntryToFastboot = onSendHuaweiEntryToFastboot,
                    onHuaweiAdbShortcut = onHuaweiAdbShortcut,
                    onBridgeAction = onBridgeAction,
                    onOpenExternalUrl = onOpenExternalUrl,
                    formatBytes = formatBytes
                )
            }

            6 -> PeerLinkSection(
                isFa = isFa,
                isBusy = isBusy,
                operationMode = peerOperationMode,
                onOperationModeChange = onPeerOperationModeChange,
                targetAdbReady = targetAdbReady,
                listenerActive = peerListenerActive,
                listenerPort = peerListenerPort,
                listenerPin = peerListenerPin,
                localIpList = peerLocalIpList,
                allowRemoteControl = peerAllowRemoteControl,
                onAllowRemoteControlChange = onPeerAllowRemoteControlChange,
                onRegeneratePin = onPeerRegeneratePin,
                onToggleListener = onPeerToggleListener,
                receivedFiles = peerReceivedFiles,
                onOpenQueueTab = { onSelectSubTab(3) },
                discoveredPeers = peerDiscoveredPeers,
                isScanningPeers = peerIsScanning,
                onScanPeers = onPeerScanPeers,
                peerHostInput = peerHostInput,
                onPeerHostInputChange = onPeerHostInputChange,
                peerPortInput = peerPortInput,
                onPeerPortInputChange = onPeerPortInputChange,
                peerPinInput = peerPinInput,
                onPeerPinInputChange = onPeerPinInputChange,
                connectedPeerInfo = peerConnectedInfo,
                onConnectPeer = onPeerConnect,
                onDisconnectPeer = onPeerDisconnect,
                onLoadPeerCodenameInLibrary = onPeerLoadCodenameInLibrary,
                enabledQueueCount = queueItems.count { it.enabled },
                onPickAndSendFileToPeer = onPeerPickAndSendFile,
                onSendEnabledQueueToPeer = onPeerSendEnabledQueue,
                onSendRemoteRebootToPeer = onPeerSendRemoteReboot,
                peerShellOutput = peerShellOutput,
                onSendRemoteShellToPeer = onPeerSendRemoteShell,
                onExportSelfApk = onPeerExportSelfApk,
                onInstallSelfViaOtgAdb = onPeerInstallSelfViaOtgAdb,
                formatBytes = formatBytes
            )

            7 -> OtgMonitorAndParsersSection(
                isFa = isFa,
                isBusy = isBusy,
                targetAdbReady = targetAdbReady,
                screenshotBytes = otgScreenshotBytes,
                targetTelemetryText = otgTelemetryText,
                onCaptureScreenAndTelemetry = onCaptureOtgScreenAndTelemetry,
                onSaveScreenshotToPictures = onSaveOtgScreenshot,
                onSendRemoteInput = onSendOtgRemoteInput,
                logcatText = otgLogcatText,
                logcatPriority = otgLogcatPriority,
                onLogcatPriorityChange = onOtgLogcatPriorityChange,
                logcatFilter = otgLogcatFilter,
                onLogcatFilterChange = onOtgLogcatFilterChange,
                onRefreshLogcat = onRefreshOtgLogcat,
                onClearLogcat = onClearOtgLogcat,
                onExportLogcat = onExportOtgLogcat,
                parsedPackageReport = parsedPackageReport,
                onPickFirmwareOrKernelPackage = onPickFirmwareOrKernelPackage,
                onExtractPacEntry = onExtractPacEntry,
                checksumReport = fileChecksumReport,
                onPickFileForChecksum = onPickFileForChecksum,
                usbDescriptorReport = usbDescriptorReport,
                onInspectAttachedUsbDescriptors = onInspectAttachedUsbDescriptors,
                formatBytes = formatBytes
            )

            else -> StockRestoreAndPatchSection(
                isFa = isFa,
                isBusy = isBusy,
                hasHostPrivilegedRoot = hasHostPrivilegedRoot,
                rootStatus = rootStatus,
                hostUnrootProbe = hostUnrootProbe,
                onProbeRootAndBackupState = onProbeHostUnrootAndBackups,
                blFile = stockBlSlot,
                officialApFile = stockOfficialApSlot,
                patchedApFile = stockPatchedApSlot,
                cpFile = stockCpSlot,
                cscFile = stockCscSlot,
                officialApInspect = stockOfficialApInspect,
                patchedApInspect = stockPatchedApInspect,
                extractedBootTar = extractedBootTarResult,
                onPickStockSlotFile = onPickStockSlotFile,
                onClearStockSlotFile = onClearStockSlotFile,
                onExtractBootTarFromAp = onExtractBootTarFromAp,
                onLaunchRootManager = onLaunchRootManagerApp,
                onRoutePackageToFlashTab = onRouteStockPackageToFlashTab,
                selfBootFile = selfRestoreBootSlot,
                selfStockRomZip = selfRestoreRomZipSlot,
                selfOptionalMagiskZip = selfRestoreMagiskZipSlot,
                onPickSelfRestoreFile = onPickSelfRestoreFile,
                onClearSelfRestoreFile = onClearSelfRestoreFile,
                onExecuteCleanSelfRestore = onExecuteCleanSelfRestore,
                formatBytes = formatBytes
            )
        }
    }

    if (showHostQueueConfirm) {
        val enabledCount = queueItems.count { it.enabled }
        AlertDialog(
            onDismissRequest = { showHostQueueConfirm = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(30.dp))
            },
            title = {
                Text(
                    text = rt.confirmHostFlashTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    text = rt.confirmHostFlashBody(enabledCount),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHostQueueConfirm = false
                        onExecuteQueueOnHostRoot()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text(rt.confirmHostFlashBtn)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showHostQueueConfirm = false }) {
                    Text(rt.cancelBtn)
                }
            }
        )
    }
}

@Composable
internal fun SubSectionButton(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = modifier
        ) {
            Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = modifier
        ) {
            Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FlashifyMultiQueueSection(
    rt: com.otgflashtool.app.i18n.RtStrings,
    isFa: Boolean,
    isBusy: Boolean,
    hasHostPrivilegedRoot: Boolean,
    queueTargetMode: MultiFlashTargetMode,
    onQueueTargetModeChange: (MultiFlashTargetMode) -> Unit,
    queueItems: List<MultiFlashQueueItem>,
    onPickQueueFilesReplace: () -> Unit,
    onPickQueueFilesAppend: () -> Unit,
    onClearQueue: () -> Unit,
    onToggleQueueItem: (String, Boolean) -> Unit,
    onCycleQueueItemType: (String) -> Unit,
    onMoveQueueItem: (String, Int) -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    queueBackupBeforeFlash: Boolean,
    onQueueBackupBeforeFlashChange: (Boolean) -> Unit,
    queueWipeCacheAfterZips: Boolean,
    onQueueWipeCacheChange: (Boolean) -> Unit,
    queuePostReboot: PostQueueRebootAction,
    onQueuePostRebootChange: (PostQueueRebootAction) -> Unit,
    targetAdbReady: Boolean,
    targetFastbootReady: Boolean,
    targetModeLabel: String,
    onRequestHostFlashConfirm: () -> Unit,
    onExecuteQueueOnTargetOtg: () -> Unit,
    onBackupHostPartitions: () -> Unit,
    formatBytes: (Long) -> String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = rt.queueTitle,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White
            )
            Text(
                text = rt.queueDesc,
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 16.sp
            )

            // Target Switch: Host Root vs Second Phone OTG
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val hostSel = queueTargetMode == MultiFlashTargetMode.HOST_ROOTED
                if (hostSel) {
                    Button(
                        onClick = { onQueueTargetModeChange(MultiFlashTargetMode.HOST_ROOTED) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isFa) "این گوشی (روت‌شده)" else "This Phone (Root)",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { onQueueTargetModeChange(MultiFlashTargetMode.TARGET_OTG) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isFa) "گوشی دوم (OTG)" else "2nd Phone (OTG)",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { onQueueTargetModeChange(MultiFlashTargetMode.HOST_ROOTED) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isFa) "این گوشی (روت‌شده)" else "This Phone (Root)",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onQueueTargetModeChange(MultiFlashTargetMode.TARGET_OTG) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isFa) "گوشی دوم (OTG)" else "2nd Phone (OTG)",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (queueTargetMode == MultiFlashTargetMode.TARGET_OTG) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isFa) {
                            "وضعیت گوشی دوم: $targetModeLabel — پشتیبانی از صف چند ZIP در TWRP/OrangeFox/CWM و اندروید روت‌شده (su → OpenRecoveryScript) یا ایمیج‌های Fastboot."
                        } else {
                            "2nd Phone Status: $targetModeLabel — supports multi-ZIP in Custom Recovery OR rooted Android target (ADB su → OpenRecoveryScript) & Fastboot images."
                        },
                        fontSize = 11.sp,
                        color = if (targetAdbReady || targetFastbootReady) Color(0xFF34D399) else Color(0xFFFCA5A5),
                        lineHeight = 16.sp
                    )
                }
            }

            // Pick Multiple Files Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPickQueueFilesReplace,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFa) "انتخاب چندگانه فایل‌ها" else "Multi-Select Files",
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onPickQueueFilesAppend,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isFa) "افزودن" else "Append",
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
                if (queueItems.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearQueue,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Queue Items List
            if (queueItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (isFa) {
                            "صف خالی است. با دکمه بالا می‌توانید هم‌زمان چندین فایل .zip و .img انتخاب کنید (در فایل‌منیجر انگشت را روی فایل اول نگه دارید و بقیه را تیک بزنید)."
                        } else {
                            "Queue is empty. Long-press in Android file picker to multi-select several .zip & .img files at once."
                        },
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 16.sp
                    )
                }
            } else {
                queueItems.forEachIndexed { idx, item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                if (item.enabled) Color(0xFF3B82F6).copy(alpha = 0.45f) else Color(0xFF1E293B),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.enabled,
                                    onCheckedChange = { onToggleQueueItem(item.id, it) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${idx + 1} · ${item.name}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatBytes(item.size),
                                        fontSize = 10.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveQueueItem(item.id, -1) },
                                    enabled = idx > 0 && !isBusy,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onMoveQueueItem(item.id, 1) },
                                    enabled = idx < queueItems.lastIndex && !isBusy,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onRemoveQueueItem(item.id) },
                                    enabled = !isBusy,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isFa) "نوع / پارتیشن هدف (برای تغییر لمس کنید):" else "Target type (tap to cycle):",
                                    fontSize = 10.sp,
                                    color = Color(0xFF94A3B8)
                                )
                                OutlinedButton(
                                    onClick = { onCycleQueueItemType(item.id) },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(
                                        text = if (isFa) item.type.labelFa else item.type.labelEn,
                                        fontSize = 10.sp,
                                        color = if (item.type.isZipPackage) Color(0xFF34D399) else Color(0xFF60A5FA),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Options
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = queueBackupBeforeFlash,
                    onCheckedChange = onQueueBackupBeforeFlashChange
                )
                Text(
                    text = if (isFa) "بکاپ خودکار boot / recovery قبل از فلش .img" else "Auto-backup boot/recovery before .img flash",
                    fontSize = 11.sp,
                    color = Color(0xFFE2E8F0)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = queueWipeCacheAfterZips,
                    onCheckedChange = onQueueWipeCacheChange
                )
                Text(
                    text = if (isFa) "پاک‌سازی Cache و Dalvik بعد از نصب ZIPها" else "Wipe Cache & Dalvik after ZIP queue",
                    fontSize = 11.sp,
                    color = Color(0xFFE2E8F0)
                )
            }

            Text(
                text = if (isFa) "عملیات پایان صف:" else "Post-queue action:",
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    PostQueueRebootAction.NONE to (if (isFa) "بدون ریبوت" else "No Reboot"),
                    PostQueueRebootAction.RECOVERY to (if (isFa) "ریبوت ریکاوری" else "Reboot Recovery"),
                    PostQueueRebootAction.SYSTEM to (if (isFa) "ریبوت سیستم" else "Reboot System"),
                    PostQueueRebootAction.BOOTLOADER to "Bootloader"
                ).forEach { (act, lbl) ->
                    val sel = queuePostReboot == act
                    if (sel) {
                        Button(
                            onClick = { onQueuePostRebootChange(act) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(lbl, fontSize = 11.sp, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onQueuePostRebootChange(act) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(lbl, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }

            // Execute Action Button
            val enabledCount = queueItems.count { it.enabled }
            if (queueTargetMode == MultiFlashTargetMode.HOST_ROOTED) {
                Button(
                    onClick = onRequestHostFlashConfirm,
                    enabled = !isBusy && hasHostPrivilegedRoot && enabledCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = rt.flashHostBtn(enabledCount),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onBackupHostPartitions,
                    enabled = !isBusy && hasHostPrivilegedRoot,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = rt.backupHostBtn,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Button(
                    onClick = onExecuteQueueOnTargetOtg,
                    enabled = !isBusy && enabledCount > 0 && (targetAdbReady || targetFastbootReady),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = rt.flashTargetBtn(enabledCount),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RecoveryAndRomFinderSection(
    isFa: Boolean,
    isBusy: Boolean,
    hostProfile: DeviceSpecProfile,
    usbTargetProfile: DeviceSpecProfile?,
    onlineCheckResult: OnlineAvailabilityResult?,
    isCheckingOnline: Boolean,
    libraryArtifacts: List<DownloadableArtifact>,
    isFetchingLibrary: Boolean,
    downloadedLibraryItems: List<DownloadedLibraryItem>,
    onCheckOnline: (String) -> Unit,
    onFetchLibraryArtifacts: (DeviceSpecProfile) -> Unit,
    onDownloadLibraryArtifact: (DownloadableArtifact, String) -> Unit,
    onAddDownloadedToQueue: (DownloadedLibraryItem) -> Unit,
    onRemoveDownloadedItem: (String) -> Unit,
    onOpenWirelessNoOtgTab: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    formatBytes: (Long) -> String
) {
    var selectedSource by remember { mutableStateOf(DeviceProfileSource.HOST) }
    var manualQuery by remember { mutableStateOf("") }
    var selectedPresetCodename by remember { mutableStateOf<String?>(null) }

    val activeProfile = when (selectedSource) {
        DeviceProfileSource.HOST -> hostProfile
        DeviceProfileSource.USB_TARGET -> usbTargetProfile ?: hostProfile
        DeviceProfileSource.MANUAL -> {
            val preset = selectedPresetCodename?.let { code ->
                CustomRomRecoveryEngine.KNOWN_DEVICES.firstOrNull { it.codename == code }
            }
            if (preset != null) CustomRomRecoveryEngine.fromPreset(preset)
            else CustomRomRecoveryEngine.buildCustomManualProfile(manualQuery)
        }
    }

    val recoveries = remember(activeProfile) { CustomRomRecoveryEngine.recommendRecoveries(activeProfile) }
    val roms = remember(activeProfile) { CustomRomRecoveryEngine.recommendCustomRoms(activeProfile) }
    val playbook = remember(activeProfile) { FirmwareLibraryEngine.buildModelPlaybook(activeProfile) }
    val matchingPresets = remember(manualQuery) { CustomRomRecoveryEngine.searchDevices(manualQuery) }

    // Card 1: Custom Recoveries Showcase + "برای کدام موبایل میخوای؟" right below!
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
            Text(
                text = if (isFa) "بخش ریکاوری‌های کاستوم (TWRP · OrangeFox · PBRP · SHRP)" else "Custom Recoveries (TWRP · OrangeFox · PBRP · SHRP)",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White
            )
            Text(
                text = if (isFa) {
                    "بهترین کاستوم ریکاوری و کاستوم رام بر اساس مشخصات سخت‌افزاری، کدنام، معماری ۳۲/۶۴ بیت و پارتیشن‌بندی گوشی انتخاب‌شده:"
                } else {
                    "Smart Custom Recovery & ROM finder matched to device codename, 32/64-bit ABI, RAM & partition layout:"
                },
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 16.sp
            )

            // Prominent "برای کدام موبایل می‌خواهی؟" Selector
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isFa) "برای کدام موبایل می‌خواهی؟" else "Which mobile phone do you want it for?",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF60A5FA)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SubSectionButton(
                            selected = selectedSource == DeviceProfileSource.HOST,
                            label = if (isFa) "همین گوشی" else "Host",
                            onClick = { selectedSource = DeviceProfileSource.HOST },
                            modifier = Modifier.weight(1f)
                        )
                        SubSectionButton(
                            selected = selectedSource == DeviceProfileSource.USB_TARGET,
                            label = if (isFa) "گوشی OTG" else "USB Target",
                            onClick = { selectedSource = DeviceProfileSource.USB_TARGET },
                            modifier = Modifier.weight(1f)
                        )
                        SubSectionButton(
                            selected = selectedSource == DeviceProfileSource.MANUAL,
                            label = if (isFa) "جستجوی مدل" else "Search Model",
                            onClick = { selectedSource = DeviceProfileSource.MANUAL },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (selectedSource == DeviceProfileSource.USB_TARGET && usbTargetProfile == null) {
                        Text(
                            text = if (isFa) {
                                "گوشی دومی در حالت ADB/Fastboot/AT متصل نیست؛ فعلاً مشخصات این گوشی مبدا نمایش داده می‌شود."
                            } else {
                                "No USB target connected in ADB/Fastboot/AT yet; showing Host specs."
                            },
                            fontSize = 10.sp,
                            color = Color(0xFFFCD34D)
                        )
                    }

                    if (selectedSource == DeviceProfileSource.MANUAL) {
                        OutlinedTextField(
                            value = manualQuery,
                            onValueChange = {
                                manualQuery = it
                                selectedPresetCodename = null
                            },
                            label = {
                                Text(
                                    if (isFa) "مدل یا کدنام گوشی را بنویسید (مثلاً a13ve, SM-A137F, vayu, Poco X3)" else "Model or codename (e.g. vayu, a13ve, SM-A528B)",
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            textStyle = TextStyle(textDirection = TextDirection.Ltr),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            matchingPresets.take(10).forEach { preset ->
                                val isSel = selectedPresetCodename == preset.codename
                                if (isSel) {
                                    Button(
                                        onClick = { selectedPresetCodename = preset.codename },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("${preset.model} (${preset.codename})", fontSize = 10.sp, maxLines = 1)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            selectedPresetCodename = preset.codename
                                            manualQuery = preset.codename
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("${preset.model} (${preset.codename})", fontSize = 10.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    // Active Spec Readout
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "${activeProfile.brand} ${activeProfile.model} · codename=${activeProfile.codename} · " +
                                "${if (activeProfile.is64Bit) "64-bit" else "32-bit ART"} · RAM=${String.format(Locale.US, "%.1f", activeProfile.ramGb)}GB · " +
                                "${activeProfile.partitionLayoutHint}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF93C5FD),
                            lineHeight = 14.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onFetchLibraryArtifacts(activeProfile) },
                            enabled = !isFetchingLibrary && !isBusy && activeProfile.codename.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isFetchingLibrary) {
                                    if (isFa) "در حال بارگیری کتابخانه..." else "Loading Library..."
                                } else {
                                    if (isFa) "دریافت فایل‌های ${activeProfile.codename}" else "Fetch Files (${activeProfile.codename})"
                                },
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { onCheckOnline(activeProfile.codename) },
                            enabled = !isCheckingOnline && activeProfile.codename.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isCheckingOnline) "..." else if (isFa) "چک رسمی" else "Verify",
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (onlineCheckResult != null && onlineCheckResult.codename.equals(activeProfile.codename, ignoreCase = true)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF064E3B).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("TWRP: ${onlineCheckResult.twrpOfficial}", fontSize = 10.sp, color = Color(0xFFA7F3D0))
                                Text("OrangeFox: ${onlineCheckResult.orangeFoxOfficial}", fontSize = 10.sp, color = Color(0xFFA7F3D0))
                                Text("LineageOS: ${onlineCheckResult.lineageOfficial}", fontSize = 10.sp, color = Color(0xFFA7F3D0))
                                Text("crDroid: ${onlineCheckResult.crDroidOfficial}", fontSize = 10.sp, color = Color(0xFFA7F3D0))
                            }
                        }
                    }
                }
            }

            // Live Auto-Downloader Library Results
            if (libraryArtifacts.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0B1220), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isFa) {
                                "کتابخانه فایل‌های آماده دانلود برای ${activeProfile.model} (${libraryArtifacts.size} فایل)"
                            } else {
                                "Ready-to-Download Firmware & Recovery Library (${libraryArtifacts.size} items)"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF34D399)
                        )
                        libraryArtifacts.forEach { art ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF111827), RoundedCornerShape(10.dp))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                                    .padding(9.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isFa) "[${art.category.labelFa}]" else "[${art.category.labelEn}]",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF38BDF8)
                                        )
                                        Text(
                                            text = if (art.sizeBytes > 0L) "${art.sourceLabel} · ${formatBytes(art.sizeBytes)}" else art.sourceLabel,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                    Text(
                                        text = art.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = art.fileName + if (art.sha256.isNotBlank()) " · SHA=${art.sha256.take(12)}..." else "",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = Color(0xFFFBBF24),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isFa) art.notesFa else art.notesEn,
                                        fontSize = 10.sp,
                                        color = Color(0xFFCBD5E1),
                                        lineHeight = 14.sp
                                    )
                                    if (art.isDirectDownload) {
                                        Button(
                                            onClick = { onDownloadLibraryArtifact(art, activeProfile.codename) },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.fillMaxWidth().height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isFa) "دانلود مستقیم داخل برنامه (Downloads/OTGFlashTool)" else "Download Inside App",
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onOpenExternalUrl(art.downloadUrl) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.fillMaxWidth().height(34.dp)
                                        ) {
                                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isFa) "باز کردن پورتال دانلود رسمی" else "Open Official Portal",
                                                fontSize = 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Downloaded Files Ready for Flashify Multi-Queue
            if (downloadedLibraryItems.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF064E3B).copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isFa) {
                                "فایل‌های دانلودشده آماده فلش (${downloadedLibraryItems.size})"
                            } else {
                                "Downloaded Library Files Ready to Flash (${downloadedLibraryItems.size})"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF34D399)
                        )
                        downloadedLibraryItems.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                                    .padding(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.fileName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.codename} · ${formatBytes(item.sizeBytes)} · ${item.savedPathLabel}",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.sp,
                                                color = Color(0xFF94A3B8),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveDownloadedItem(item.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Button(
                                        onClick = { onAddDownloadedToQueue(item) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.fillMaxWidth().height(32.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isFa) "افزودن یک‌لمسی به صف فلش (Flashify Queue)" else "1-Tap Add to Flash Queue",
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Unified Model Playbook (All-In-One Guide + File Checklist)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF6366F1).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isFa) {
                            "راهنمای جامع یک‌جا برای ${playbook.deviceTitle}"
                        } else {
                            "All-In-One Flashing Playbook: ${playbook.deviceTitle}"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFFA5B4FC)
                    )
                    Text(
                        text = (if (isFa) "آنلاک بوت‌لودر: " else "Unlock Bootloader: ") +
                            (if (isFa) playbook.unlockMethodFa else playbook.unlockMethodEn),
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 16.sp
                    )
                    Text(
                        text = (if (isFa) "کلیدهای سخت‌افزاری: " else "Button Combos: ") +
                            (if (isFa) playbook.buttonComboFa else playbook.buttonComboEn),
                        fontSize = 11.sp,
                        color = Color(0xFFFBBF24),
                        lineHeight = 16.sp
                    )
                    HorizontalDivider(color = Color(0xFF1E293B))
                    Text(
                        text = if (isFa) "چک‌لیست تمام فایل‌های مورد نیاز (تا چندجا دنبال فایل نگردید):" else "Complete Required Files Checklist:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = Color(0xFF34D399)
                    )
                    (if (isFa) playbook.requiredFilesChecklistFa else playbook.requiredFilesChecklistEn).forEach { req ->
                        Text(
                            text = "• $req",
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 15.sp
                        )
                    }
                    HorizontalDivider(color = Color(0xFF1E293B))
                    Text(
                        text = if (isFa) "مراحل فلش گام‌به‌گام:" else "Step-by-Step Guide:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = Color(0xFF60A5FA)
                    )
                    (if (isFa) playbook.stepByStepFa else playbook.stepByStepEn).forEachIndexed { i, step ->
                        Text(
                            text = "${i + 1}. $step",
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // Dedicated Android 4.x & No-OTG Solutions Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1B4B).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isFa) "گوشی‌های اندروید ۴ و بدون OTG چه کنیم؟" else "Android 4.x & Devices Without OTG Support",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFFCD34D)
                        )
                    }
                    Text(
                        text = if (isFa) playbook.android4NoOtgNotesFa else playbook.android4NoOtgNotesEn,
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 17.sp
                    )
                    Button(
                        onClick = onOpenWirelessNoOtgTab,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth().height(34.dp)
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isFa) "باز کردن اتصال بی‌سیم (ADB Wi-Fi :5555 / NetOdin)" else "Open Wireless Mode (ADB Wi-Fi :5555 / NetOdin)",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Custom Recovery Cards
            recoveries.forEach { rec ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rec.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${rec.recommendedScore}%",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF34D399)
                            )
                        }
                        Text(
                            text = if (isFa) rec.badgeFa else rec.badgeEn,
                            fontSize = 10.sp,
                            color = Color(0xFF60A5FA),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isFa) rec.summaryFa else rec.summaryEn,
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 16.sp
                        )
                        Text(
                            text = if (isFa) "پارتیشن فلش: ${rec.flashPartitionHint}" else "Flash target: ${rec.flashPartitionHint}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFFBBF24)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenExternalUrl(rec.officialDeviceUrl) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(32.dp)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isFa) "صفحه رسمی" else "Official", fontSize = 10.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenExternalUrl(rec.searchUrl) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(32.dp)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isFa) "جستجو در XDA" else "Search XDA", fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    // Card 2: Best Custom ROMs Ranked for Selected Phone
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isFa) {
                    "پیشنهاد بهترین کاستوم رام‌ها برای ${activeProfile.model} (${activeProfile.codename})"
                } else {
                    "Best Custom ROMs for ${activeProfile.model} (${activeProfile.codename})"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White
            )
            roms.forEach { rom ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rom.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${rom.score}%",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFFC084FC)
                            )
                        }
                        Text(
                            text = if (isFa) rom.matchTierFa else rom.matchTierEn,
                            fontSize = 10.sp,
                            color = Color(0xFF34D399),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isFa) rom.reasonFa else rom.reasonEn,
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 16.sp
                        )
                        Text(
                            text = if (isFa) "روش نصب: ${rom.flashMethodFa}" else "Flash via: ${rom.flashMethodEn}",
                            fontSize = 10.sp,
                            color = Color(0xFF93C5FD)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenExternalUrl(rom.officialUrl) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(32.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isFa) "دانلود رسمی" else "Official", fontSize = 10.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenExternalUrl(rom.xdaSearchUrl) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(32.dp)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isFa) "انجمن XDA" else "XDA Thread", fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiBrandFlasherCard(
    isFa: Boolean,
    isBusy: Boolean,
    targetFastbootReady: Boolean,
    selectedBrand: BrandFlashProfile,
    onSelectBrand: (BrandFlashProfile) -> Unit,
    lowLevelProbe: LowLevelChipsetProbeResult?,
    fastbootAllVars: List<Pair<String, String>>,
    onReadFastbootAllVars: () -> Unit,
    packageResult: BrandPackageInspectResult?,
    packageSteps: List<BrandFirmwareStep>,
    onPickPackage: () -> Unit,
    onClearPackage: () -> Unit,
    onToggleStep: (String, Boolean) -> Unit,
    onFlashPackage: () -> Unit,
    onRunOemCommand: (String) -> Unit,
    formatBytes: (Long) -> String
) {
    var pendingConfirmCmd by remember { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF6366F1).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color(0xFF818CF8), modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFa) "موتور فلش همه برندها (Motorola / Pixel / OnePlus / OPPO / Sony / Nokia / HTC / Vivo / Infinix...)" else "Universal Multi-Brand Firmware & OTG Flasher",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                    Text(
                        text = if (isFa) {
                            "پشتیبانی بومی OTG از پکیج‌های رسمی Motorola XML، Factory Image گوگل پیکسل، Fastboot ZIP همه برندها، دستورات OEM اختصاصی و شناسایی سطح پایین EDL 9008 / MTK BROM / Sony S1 / LG LAF / Unisoc."
                        } else {
                            "Native OTG support for Motorola flashfile.xml, Google Pixel Factory ZIP, multi-brand Fastboot archives, OEM bootloader commands & EDL 9008 / MTK / Sony S1 / LG LAF / Unisoc probes."
                        },
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 14.sp
                    )
                }
            }

            if (lowLevelProbe != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${lowLevelProbe.headline} — ${lowLevelProbe.chipName}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFFBBF24)
                        )
                        lowLevelProbe.details.forEach { d ->
                            Text(
                                text = d,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                        Text(
                            text = if (isFa) lowLevelProbe.nextActionFa else lowLevelProbe.nextActionEn,
                            fontSize = 10.sp,
                            color = Color(0xFF93C5FD),
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // Brand selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BrandFlashProfile.values().forEach { brand ->
                    val sel = selectedBrand == brand
                    val label = if (isFa) brand.displayNameFa else brand.displayNameEn
                    if (sel) {
                        Button(
                            onClick = { onSelectBrand(brand) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(label, fontSize = 10.sp, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onSelectBrand(brand) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(label, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }

            // Selected Brand Spec Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isFa) selectedBrand.displayNameFa else selectedBrand.displayNameEn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFA5B4FC)
                        )
                        Text(
                            text = "USB: ${selectedBrand.usbVidLabel}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF34D399)
                        )
                    }
                    Text(
                        text = if (isFa) "کلید سخت‌افزاری: ${selectedBrand.keyComboFa}" else "Hardware Keys: ${selectedBrand.keyComboEn}",
                        fontSize = 10.sp,
                        color = Color(0xFFFCD34D),
                        lineHeight = 14.sp
                    )
                    Text(
                        text = if (isFa) selectedBrand.guideFa else selectedBrand.guideEn,
                        fontSize = 10.sp,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 14.sp
                    )
                }
            }

            // OEM / Fastboot Commands Strip
            Text(
                text = if (isFa) "دستورات سریع بوت‌لودر و سرویس (${if (targetFastbootReady) "Fastboot متصل ✅" else "در انتظار اتصال Fastboot"}):" else "OEM Bootloader Commands (${if (targetFastbootReady) "Fastboot Ready ✅" else "Connect in Fastboot"}):",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (targetFastbootReady) Color(0xFF34D399) else Color(0xFF94A3B8)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedBrand.oemCommands.forEach { cmd ->
                    OutlinedButton(
                        onClick = {
                            if (cmd.requiresConfirm) {
                                pendingConfirmCmd = cmd.command
                            } else if (cmd.command == "getvar:all") {
                                onReadFastbootAllVars()
                            } else {
                                onRunOemCommand(cmd.command)
                            }
                        },
                        enabled = !isBusy && targetFastbootReady,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = if (isFa) cmd.labelFa else cmd.labelEn,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            if (fastbootAllVars.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "fastboot getvar:all (${fastbootAllVars.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF60A5FA)
                        )
                        fastbootAllVars.take(32).forEach { (k, v) ->
                            Text(
                                text = "$k: $v",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF1F2937))

            // Multi-Brand Package Picker & Batch Flasher
            Text(
                text = if (isFa) "فلش خودکار پکیج رام برندها (.zip / Pixel Factory / Motorola flashfile.xml)" else "Batch Brand Firmware Package Flasher (.zip / Pixel Factory / Moto flashfile.xml)",
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = Color(0xFFA5B4FC)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPickPackage,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = packageResult?.packageName ?: if (isFa) "انتخاب پکیج رام (.zip / .xml)" else "Pick Brand ROM (.zip / .xml)",
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (packageResult != null) {
                    IconButton(onClick = onClearPackage, enabled = !isBusy) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color(0xFFF87171))
                    }
                }
            }

            if (packageResult != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isFa) packageResult.formatLabelFa else packageResult.formatLabelEn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFF34D399)
                        )
                        if (packageResult.metadataSummary.isNotBlank()) {
                            Text(
                                text = packageResult.metadataSummary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFF93C5FD)
                            )
                        }
                        if (packageResult.hasPayloadBin && packageSteps.isEmpty()) {
                            Text(
                                text = if (isFa) {
                                    "این فایل از فرمت جدید payload.bin (OTA A/B) استفاده می‌کند؛ برای نصب روی گوشی، از بخش «صف چندگانه» با حالت ADB Sideload در ریکاوری استفاده کنید."
                                } else {
                                    "Modern CrAU payload.bin OTA detected; flash this zip via ADB Sideload in Recovery."
                                },
                                fontSize = 10.sp,
                                color = Color(0xFFFBBF24),
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }

            if (packageSteps.isNotEmpty()) {
                val enabledCount = packageSteps.count { it.enabled && it.stepType != BrandPackageStepType.INFO_ONLY }
                packageSteps.take(40).forEachIndexed { idx, step ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = step.enabled,
                                onCheckedChange = { onToggleStep(step.id, it) },
                                enabled = !isBusy
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val title = when (step.stepType) {
                                    BrandPackageStepType.FLASH -> "#${idx + 1} flash:${step.partition}"
                                    BrandPackageStepType.ERASE -> "#${idx + 1} erase:${step.partition}"
                                    else -> "#${idx + 1} ${step.commandArg}"
                                }
                                Text(
                                    text = title,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                                val sub = buildString {
                                    if (step.sourceEntryPath.isNotBlank()) append(step.sourceEntryPath.substringAfterLast('/'))
                                    if (step.sizeBytes > 0L) append(" (${formatBytes(step.sizeBytes)})")
                                    if (step.note.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(step.note)
                                    }
                                }
                                if (sub.isNotBlank()) {
                                    Text(text = sub, fontSize = 10.sp, color = Color(0xFF94A3B8), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (packageSteps.size > 40) {
                    Text(
                        text = if (isFa) "... و ${packageSteps.size - 40} مرحله دیگر" else "... +${packageSteps.size - 40} more steps",
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                Button(
                    onClick = onFlashPackage,
                    enabled = !isBusy && targetFastbootReady && enabledCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFa) "شروع فلش پکیج برند ($enabledCount مرحله) در Fastboot OTG" else "Flash Brand Package ($enabledCount steps) via Fastboot OTG",
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    val confirmCmd = pendingConfirmCmd
    if (confirmCmd != null) {
        AlertDialog(
            onDismissRequest = { pendingConfirmCmd = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(28.dp))
            },
            title = {
                Text(if (isFa) "تایید اجرای دستور حساس Fastboot" else "Confirm Fastboot OEM Command", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            },
            text = {
                Text(
                    text = if (isFa) {
                        "آیا مطمئن هستید می‌خواهید دستور «fastboot $confirmCmd» را روی گوشی متصل اجرا کنید؟ آنلاک یا قفل کردن بوت‌لودر در اکثر برندها اطلاعات کاربر را پاک می‌کند."
                    } else {
                        "Run 'fastboot $confirmCmd' on the connected device? Bootloader unlock/lock commands usually wipe user data."
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmCmd = null
                        onRunOemCommand(confirmCmd)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text(if (isFa) "اجرا" else "Execute")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingConfirmCmd = null }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun HuaweiAndToolkitSection(
    isFa: Boolean,
    isBusy: Boolean,
    targetFastbootReady: Boolean,
    targetAdbReady: Boolean,
    huaweiFbInfo: HuaweiFastbootDeviceInfo?,
    huaweiUpdateEntries: List<HuaweiUpdatePartitionEntry>,
    huaweiUpdateFileName: String,
    onReadHuaweiFastbootInfo: () -> Unit,
    onSendHuaweiUnlockCode: (String, Boolean) -> Unit,
    onPickHuaweiUpdateApp: () -> Unit,
    onExtractHuaweiEntry: (HuaweiUpdatePartitionEntry) -> Unit,
    onSendHuaweiEntryToFastboot: (HuaweiUpdatePartitionEntry) -> Unit,
    onHuaweiAdbShortcut: (String) -> Unit,
    onBridgeAction: (InAppBridgeAction) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    formatBytes: (Long) -> String
) {
    var unlockCodeInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(RepairToolCategory.ALL) }
    var toolkitSearch by remember { mutableStateOf("") }

    // 1) Huawei & Honor Dedicated Card
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(20.dp))
                Text(
                    text = if (isFa) "ماژول تخصصی هواوی و آنر (Huawei / Honor)" else "Huawei & Honor Service Module",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )
            }
            Text(
                text = if (isFa) {
                    "خواندن اطلاعات EMUI/MagicOS، پارتیشن‌های ویژه (recovery_ramdisk / erecovery_ramdisk / kernel / ramdisk)، آنلاک با کد ۱۶ رقمی، ریبوت eRecovery و استخراج/تحلیل پکیج UPDATE.APP."
                } else {
                    "Read EMUI/MagicOS bootloader info, manage recovery_ramdisk/kernel/ramdisk, unlock with 16-digit code, reboot eRecovery & parse/extract UPDATE.APP."
                },
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 16.sp
            )

            if (huaweiFbInfo != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = huaweiFbInfo.rawLines.joinToString("\n"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Color(0xFFFCA5A5),
                        lineHeight = 15.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onReadHuaweiFastbootInfo,
                    enabled = !isBusy && targetFastbootReady,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isFa) "خواندن Huawei Fastboot" else "Read Huawei Fastboot",
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { onHuaweiAdbShortcut("erecover") },
                    enabled = !isBusy && targetAdbReady,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isFa) "ورود به eRecovery" else "Reboot eRecovery",
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedTextField(
                value = unlockCodeInput,
                onValueChange = { unlockCodeInput = it },
                label = {
                    Text(
                        if (isFa) "کد آنلاک بوت‌لودر هواوی (۱۶ کاراکتر) — اختیاری" else "Huawei Bootloader Unlock Code (optional)",
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                },
                textStyle = TextStyle(textDirection = TextDirection.Ltr),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSendHuaweiUnlockCode(unlockCodeInput, false) },
                    enabled = !isBusy && targetFastbootReady && unlockCodeInput.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("oem unlock", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSendHuaweiUnlockCode(unlockCodeInput, true) },
                    enabled = !isBusy && targetFastbootReady && unlockCodeInput.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("oem relock", fontSize = 11.sp, maxLines = 1)
                }
            }

            HorizontalDivider(color = Color(0xFF1F2937))

            Text(
                text = if (isFa) "اسکنر و استخراج پارتیشن از فایل UPDATE.APP" else "Huawei UPDATE.APP Partition Scanner & Extractor",
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = Color(0xFFFCA5A5)
            )
            OutlinedButton(
                onClick = onPickHuaweiUpdateApp,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = huaweiUpdateFileName.ifBlank {
                        if (isFa) "انتخاب فایل UPDATE.APP هواوی / آنر" else "Pick Huawei UPDATE.APP"
                    },
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (huaweiUpdateEntries.isNotEmpty()) {
                Text(
                    text = if (isFa) "${huaweiUpdateEntries.size} پارتیشن داخل UPDATE.APP یافت شد:" else "${huaweiUpdateEntries.size} modules found inside UPDATE.APP:",
                    fontSize = 11.sp,
                    color = Color(0xFF34D399)
                )
                huaweiUpdateEntries.take(30).forEach { entry ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.name} → ${entry.fastbootPartitionHint}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "${formatBytes(entry.dataSize)} · ${entry.date.ifBlank { entry.hardwareId }}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { onExtractHuaweiEntry(entry) },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(if (isFa) "استخراج .img" else "Extract", fontSize = 10.sp)
                                }
                                if (targetFastbootReady) {
                                    Button(
                                        onClick = { onSendHuaweiEntryToFastboot(entry) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(if (isFa) "فلش" else "Flash", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 2) Comprehensive Mobile Repair Tools, Boxes & Dongles Hub
    val filteredTools = remember(selectedCategory, toolkitSearch) {
        RepairToolkitCatalog.filterTools(selectedCategory, toolkitSearch)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF06B6D4).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFF22D3EE), modifier = Modifier.size(20.dp))
                Text(
                    text = if (isFa) "دستیار جامع باکس‌ها، دانگل‌ها و ابزارهای تعمیراتی دنیا" else "Global Repair Boxes, Dongles & Free Tools Hub",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )
            }
            Text(
                text = if (isFa) {
                    "بهره‌گیری یکپارچه از منطق و گردش‌کار تمام ابزارهای رایگان و حرفه‌ای (Chimera, UnlockTool, Z3X, Octoplus, Hydra, UMT, EFT, Pandora, Infinity CM2, HCU, Odin, Mi Flash, SP Flash, QFIL, EasyJTAG, Borneo و...) همراه با اجرای معادل OTG داخل همین برنامه."
                } else {
                    "Unified directory & OTG workflow bridges across Chimera, UnlockTool, Z3X, Octoplus, Hydra, UMT, EFT, Pandora, CM2, HCU, Odin, SP Flash, QFIL, EasyJTAG & more."
                },
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 16.sp
            )

            OutlinedTextField(
                value = toolkitSearch,
                onValueChange = { toolkitSearch = it },
                label = { Text(if (isFa) "جستجوی باکس، ابزار یا برند (مثل Chimera, Huawei, MTK, QFIL)" else "Search box, tool or brand", fontSize = 11.sp, maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RepairToolCategory.values().forEach { cat ->
                    val sel = selectedCategory == cat
                    val lbl = if (isFa) cat.labelFa else cat.labelEn
                    if (sel) {
                        Button(
                            onClick = { selectedCategory = cat },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(lbl, fontSize = 10.sp, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { selectedCategory = cat },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(lbl, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }

            filteredTools.forEach { tool ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tool.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (tool.isFree) (if (isFa) "رایگان" else "FREE") else (if (isFa) "تخصصی/پولی" else "PRO"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (tool.isFree) Color(0xFF34D399) else Color(0xFFFBBF24)
                            )
                        }
                        Text(
                            text = "${tool.supportedScope} · ${if (isFa) tool.licenseNoteFa else tool.licenseNoteEn}",
                            fontSize = 10.sp,
                            color = Color(0xFF60A5FA)
                        )
                        Text(
                            text = if (isFa) tool.descFa else tool.descEn,
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 16.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (tool.bridgeAction != null) {
                                Button(
                                    onClick = { onBridgeAction(tool.bridgeAction) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1.3f).height(32.dp)
                                ) {
                                    Text(
                                        text = if (isFa) tool.bridgeLabelFa else tool.bridgeLabelEn,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onOpenExternalUrl(tool.officialUrl) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(0.7f).height(32.dp)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isFa) "سایت رسمی" else "Website", fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
