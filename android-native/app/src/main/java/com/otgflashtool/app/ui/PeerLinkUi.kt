package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.tools.AppOperationMode
import com.otgflashtool.app.tools.DiscoveredPeer
import com.otgflashtool.app.tools.PeerDeviceInfo
import com.otgflashtool.app.tools.PeerReceivedFile
import com.otgflashtool.app.tools.PeerRemoteRebootTarget

@Composable
fun PeerLinkSection(
    isFa: Boolean,
    isBusy: Boolean,
    operationMode: AppOperationMode,
    onOperationModeChange: (AppOperationMode) -> Unit,
    targetAdbReady: Boolean,
    // Listener (Phone 2) states
    listenerActive: Boolean,
    listenerPort: Int,
    listenerPin: String,
    localIpList: List<String>,
    allowRemoteControl: Boolean,
    onAllowRemoteControlChange: (Boolean) -> Unit,
    onRegeneratePin: () -> Unit,
    onToggleListener: () -> Unit,
    receivedFiles: List<PeerReceivedFile>,
    onOpenQueueTab: () -> Unit,
    // Controller (Phone 1) states
    discoveredPeers: List<DiscoveredPeer>,
    isScanningPeers: Boolean,
    onScanPeers: () -> Unit,
    peerHostInput: String,
    onPeerHostInputChange: (String) -> Unit,
    peerPortInput: String,
    onPeerPortInputChange: (String) -> Unit,
    peerPinInput: String,
    onPeerPinInputChange: (String) -> Unit,
    connectedPeerInfo: PeerDeviceInfo?,
    onConnectPeer: () -> Unit,
    onDisconnectPeer: () -> Unit,
    onLoadPeerCodenameInLibrary: (PeerDeviceInfo) -> Unit,
    enabledQueueCount: Int,
    onPickAndSendFileToPeer: () -> Unit,
    onSendEnabledQueueToPeer: () -> Unit,
    onSendRemoteRebootToPeer: (PeerRemoteRebootTarget) -> Unit,
    peerShellOutput: String,
    onSendRemoteShellToPeer: (String) -> Unit,
    // Self APK distribution
    onExportSelfApk: () -> Unit,
    onInstallSelfViaOtgAdb: () -> Unit,
    formatBytes: (Long) -> String
) {
    val clipboard = LocalClipboardManager.current
    var remoteCmd by remember { mutableStateOf("getprop ro.product.device; id") }
    var pendingRemoteReboot by remember { mutableStateOf<PeerRemoteRebootTarget?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1) Operation Mode Header + Standalone vs App-to-App Dual Mode Switcher
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF06B6D4).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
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
                        Icons.Default.Wifi,
                        contentDescription = null,
                        tint = Color(0xFF22D3EE),
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFa) {
                                "حالت دوگانه: تکی (Standalone) + اتصال دو برنامه به هم (Peer Link)"
                            } else {
                                "Dual Mode: Standalone + App-to-App Peer Link"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isFa) {
                                "حالت پیش‌فرض «تکی» بدون نیاز به هیچ دستگاه اضافی کار می‌کند. با نصب این برنامه روی گوشی دوم، دو گوشی از طریق هات‌اسپات یا وای‌فای مستقیم به هم متصل می‌شوند."
                            } else {
                                "Default Standalone mode works independently as always. Install this app on a 2nd phone to pair directly over Wi-Fi / Hotspot for ROM beaming & remote control."
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 16.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppOperationMode.values().forEach { mode ->
                        val selected = operationMode == mode
                        val accent = when (mode) {
                            AppOperationMode.STANDALONE -> Color(0xFF10B981)
                            AppOperationMode.HOST_CONTROLLER -> Color(0xFF3B82F6)
                            AppOperationMode.TARGET_LISTENER -> Color(0xFF06B6D4)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (selected) accent.copy(alpha = 0.16f) else Color(0xFF020617),
                                    RoundedCornerShape(10.dp)
                                )
                                .border(
                                    1.dp,
                                    if (selected) accent else Color(0xFF1E293B),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onOperationModeChange(mode) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isFa) mode.labelFa else mode.labelEn,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = if (selected) Color.White else Color(0xFFCBD5E1)
                                    )
                                    Text(
                                        text = when (mode) {
                                            AppOperationMode.STANDALONE -> if (isFa) {
                                                "تمام ابزارهای OTG، Odin، ADB/Fastboot، ترمینال، روت و کتابخانه روی همین گوشی فعال هستند."
                                            } else {
                                                "Single-phone independent operation for all USB OTG, ADB, Fastboot, Root & Library tools."
                                            }
                                            AppOperationMode.HOST_CONTROLLER -> if (isFa) {
                                                "گوشی اول: جستجو و اتصال به برنامه گوشی دوم، ارسال مستقیم رام/صف، خواندن مدل و کنترل ریبوت ریموت."
                                            } else {
                                                "Phone 1: Discover & pair with 2nd phone app, push ROMs/queues, read live codename & remote reboot."
                                            }
                                            AppOperationMode.TARGET_LISTENER -> if (isFa) {
                                                "گوشی دوم: باز کردن سرور LAN با کد PIN برای دریافت فایل‌ها و اجرای دستورات از گوشی اول."
                                            } else {
                                                "Phone 2: Open PIN-protected LAN listener to receive ROMs/queues directly and accept optional remote actions."
                                            }
                                        },
                                        fontSize = 10.sp,
                                        color = Color(0xFF94A3B8),
                                        lineHeight = 14.sp
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 1-Tap Self APK Export & Direct OTG Install
                HorizontalDivider(color = Color(0xFF1F2937))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportSelfApk,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isFa) "خروجی APK برای گوشی ۲" else "Export App APK",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onInstallSelfViaOtgAdb,
                        enabled = !isBusy && targetAdbReady,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isFa) "نصب روی گوشی ۲ (OTG)" else "Install via OTG ADB",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2) TARGET LISTENER VIEW (Phone 2)
        if (operationMode == AppOperationMode.TARGET_LISTENER) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (listenerActive) Color(0xFF10B981).copy(alpha = 0.7f) else Color(0xFF334155),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isFa) "گیرنده / گوشی هدف (Target Listener)" else "Target Listener Server (Phone 2)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (listenerActive) {
                                if (isFa) "آنلاین (TCP $listenerPort) 🟢" else "LIVE (TCP $listenerPort) 🟢"
                            } else {
                                if (isFa) "خاموش" else "OFFLINE"
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = if (listenerActive) Color(0xFF34D399) else Color(0xFF94A3B8)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val ipDisplay = if (localIpList.isEmpty()) "Hotspot / Wi-Fi IP unavailable" else localIpList.joinToString(" | ")
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "IP: $ipDisplay · Port: $listenerPort",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = Color(0xFF93C5FD)
                                    )
                                    Text(
                                        text = "Pairing PIN: $listenerPin",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color(0xFF34D399)
                                    )
                                }
                                Row {
                                    IconButton(onClick = onRegeneratePin) {
                                        Icon(Icons.Default.Refresh, contentDescription = "New PIN", tint = Color(0xFF60A5FA))
                                    }
                                    IconButton(onClick = {
                                        val primaryIp = localIpList.firstOrNull() ?: ""
                                        clipboard.setText(AnnotatedString("$primaryIp:$listenerPort PIN=$listenerPin"))
                                    }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = Color(0xFF94A3B8))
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isFa) {
                                    "اجازه ریبوت (از جمله MTK Preloader) و اجرای دستور از راه دور"
                                } else {
                                    "Allow remote reboot (incl. MTK Preloader) & shell commands"
                                },
                                fontSize = 11.sp,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                        Switch(
                            checked = allowRemoteControl,
                            onCheckedChange = onAllowRemoteControlChange
                        )
                    }

                    Button(
                        onClick = onToggleListener,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (listenerActive) Color(0xFFDC2626) else Color(0xFF0891B2)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (listenerActive) Icons.Default.Close else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (listenerActive) {
                                if (isFa) "توقف سرور دریافت (Peer Listener)" else "Stop Peer Listener Server"
                            } else {
                                if (isFa) "روشن کردن سرور دریافت و انتظار برای گوشی اول" else "Start Peer Listener Server"
                            },
                            fontSize = 12.sp
                        )
                    }

                    if (receivedFiles.isNotEmpty()) {
                        HorizontalDivider(color = Color(0xFF1F2937))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isFa) "فایل‌های دریافت‌شده (${receivedFiles.size})" else "Received Files (${receivedFiles.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF34D399)
                            )
                            OutlinedButton(
                                onClick = onOpenQueueTab,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(if (isFa) "باز کردن صف چندگانه" else "Open Multi-Queue", fontSize = 10.sp)
                            }
                        }
                        receivedFiles.take(8).forEach { rf ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "${rf.fileName} (${formatBytes(rf.sizeBytes)}) ✅",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${rf.savedPathLabel} · SHA=${rf.sha256.take(12)}...",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3) HOST CONTROLLER VIEW (Phone 1)
        if (operationMode == AppOperationMode.HOST_CONTROLLER) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (connectedPeerInfo != null) Color(0xFF10B981).copy(alpha = 0.65f) else Color(0xFF3B82F6).copy(alpha = 0.5f),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isFa) "کنترل‌کننده / گوشی اول (اتصال به برنامه گوشی دوم)" else "Host Controller (Pair with 2nd Phone App)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )

                    OutlinedButton(
                        onClick = onScanPeers,
                        enabled = !isBusy && !isScanningPeers,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isScanningPeers) {
                                if (isFa) "در حال اسکن شبکه و هات‌اسپات (UDP)..." else "Scanning Wi-Fi / Hotspot (UDP)..."
                            } else {
                                if (isFa) "جستجوی خودکار گوشی‌های دارای OTG FlashTool" else "Auto-Discover Peer Apps (UDP LAN Scan)"
                            },
                            fontSize = 11.sp
                        )
                    }

                    if (discoveredPeers.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            discoveredPeers.forEach { dpItem ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                                        .border(1.dp, Color(0xFF2563EB).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            onPeerHostInputChange(dpItem.ip)
                                            onPeerPortInputChange(dpItem.port.toString())
                                        }
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(16.dp))
                                            Column {
                                                Text(
                                                    text = "${dpItem.deviceLabel} (${dpItem.codename.ifBlank { "?" }})",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "${dpItem.ip}:${dpItem.port} · ${dpItem.appVersion}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp,
                                                    color = Color(0xFF93C5FD)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (isFa) "انتخاب" else "Select",
                                            fontSize = 11.sp,
                                            color = Color(0xFF34D399),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = peerHostInput,
                            onValueChange = onPeerHostInputChange,
                            label = { Text("IP", fontSize = 11.sp) },
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                            singleLine = true,
                            modifier = Modifier.weight(1.7f)
                        )
                        OutlinedTextField(
                            value = peerPortInput,
                            onValueChange = onPeerPortInputChange,
                            label = { Text("Port", fontSize = 11.sp) },
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = peerPinInput,
                            onValueChange = onPeerPinInputChange,
                            label = { Text("PIN", fontSize = 11.sp) },
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onConnectPeer,
                            enabled = !isBusy && peerHostInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (connectedPeerInfo != null) {
                                    if (isFa) "بروزرسانی اتصال" else "Refresh Peer"
                                } else {
                                    if (isFa) "اتصال به گوشی دوم" else "Connect Peer"
                                },
                                fontSize = 12.sp
                            )
                        }
                        if (connectedPeerInfo != null) {
                            OutlinedButton(onClick = onDisconnectPeer) {
                                Text(if (isFa) "قطع" else "Disconnect", fontSize = 11.sp, color = Color(0xFFF87171))
                            }
                        }
                    }

                    connectedPeerInfo?.let { peer ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFF10B981).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "متصل ✅: ${peer.brand} ${peer.model} (${peer.codename})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF34D399)
                                )
                                Text(
                                    text = "SDK=${peer.sdkInt} · ABI=${peer.abiLabel} · A/B=${peer.isAb} · Battery=${peer.batteryPct}% · Root=${peer.hasRoot} · Shizuku=${peer.shizukuReady}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = Color(0xFF93C5FD)
                                )
                                OutlinedButton(
                                    onClick = { onLoadPeerCodenameInLibrary(peer) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isFa) {
                                            "جستجوی ریکاوری و رام برای مدل گوشی مقابل (${peer.codename})"
                                        } else {
                                            "Load Peer (${peer.codename}) in ROM Library"
                                        },
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // File & Queue Beam Section
                        HorizontalDivider(color = Color(0xFF1F2937))
                        Text(
                            text = if (isFa) "ارسال مستقیم فایل / صف فلش روی شبکه به گوشی مقابل" else "Direct LAN Beam to Companion App",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPickAndSendFileToPeer,
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isFa) "انتخاب و ارسال فایل" else "Send File",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = onSendEnabledQueueToPeer,
                                enabled = !isBusy && enabledQueueCount > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isFa) "ارسال کل صف ($enabledQueueCount)" else "Beam Queue ($enabledQueueCount)",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Remote Reboot Matrix (Including MTK Preloader!)
                        HorizontalDivider(color = Color(0xFF1F2937))
                        Text(
                            text = if (isFa) "ریبوت از راه دور گوشی مقابل (نیازمند اجازه روی گوشی دوم)" else "Remote Reboot Control",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFFBBF24)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PeerRemoteRebootTarget.values().forEach { rTarget ->
                                val isWarn = rTarget == PeerRemoteRebootTarget.MTK_PRELOADER || rTarget == PeerRemoteRebootTarget.EDL
                                OutlinedButton(
                                    onClick = { pendingRemoteReboot = rTarget },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isFa) rTarget.labelFa else rTarget.labelEn,
                                        fontSize = 11.sp,
                                        color = if (isWarn) Color(0xFFFBBF24) else Color(0xFF93C5FD)
                                    )
                                }
                            }
                        }

                        // Remote Shell Section
                        HorizontalDivider(color = Color(0xFF1F2937))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "getprop ro.product.device; getprop ro.build.version.release",
                                "cat /proc/partitions | head -n 20",
                                "getprop ro.boot.slot_suffix",
                                "getenforce"
                            ).forEach { preset ->
                                OutlinedButton(
                                    onClick = { remoteCmd = preset },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text(preset.take(28), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = remoteCmd,
                            onValueChange = { remoteCmd = it },
                            label = { Text(if (isFa) "دستور شل روی برنامه گوشی مقابل" else "Remote Shell Command", fontSize = 11.sp) },
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSendRemoteShellToPeer(remoteCmd) },
                            enabled = !isBusy && remoteCmd.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isFa) "اجرای دستور روی گوشی مقابل" else "Execute Remote Command", fontSize = 12.sp)
                        }
                        if (peerShellOutput.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = peerShellOutput,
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

    pendingRemoteReboot?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemoteReboot = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(28.dp))
            },
            title = {
                Text(
                    text = if (isFa) "تایید ریبوت از راه دور" else "Confirm Remote Reboot",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    text = if (isFa) {
                        "دستور «${target.labelFa}» به گوشی متصل ارسال شود؟"
                    } else {
                        "Send remote reboot (${target.labelEn}) to connected peer phone?"
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = target
                        pendingRemoteReboot = null
                        onSendRemoteRebootToPeer(chosen)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                ) {
                    Text(if (isFa) "اجرا" else "Reboot Peer")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingRemoteReboot = null }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }
}
