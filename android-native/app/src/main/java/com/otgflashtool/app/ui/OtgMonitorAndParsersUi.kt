package com.otgflashtool.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.tools.FileChecksumReport
import com.otgflashtool.app.tools.MultiAppToolboxEngine
import com.otgflashtool.app.tools.ParsedPackageReport
import com.otgflashtool.app.tools.UnisocPacEntry

@Composable
fun OtgLiveMonitorAndEcosystemSection(
    isFa: Boolean,
    isBusy: Boolean,
    targetAdbReady: Boolean,
    // 1) Screen Mirror & Broken-Touch Remote Control (Bugjaeger + aShell You)
    screenshotBytes: ByteArray?,
    targetTelemetryText: String,
    onCaptureScreenAndTelemetry: () -> Unit,
    onSaveScreenshotToPictures: () -> Unit,
    onSendRemoteInput: (String) -> Unit,
    // 2) Live Logcat Viewer (aShell You)
    logcatText: String,
    logcatPriority: String,
    onLogcatPriorityChange: (String) -> Unit,
    logcatFilter: String,
    onLogcatFilterChange: (String) -> Unit,
    onRefreshLogcat: () -> Unit,
    onClearLogcat: () -> Unit,
    onExportLogcat: () -> Unit
) {
    var tapXInput by remember { mutableStateOf("540") }
    var tapYInput by remember { mutableStateOf("1200") }

    val decodedScreen = remember(screenshotBytes) {
        if (screenshotBytes != null && screenshotBytes.size > 32) {
            runCatching {
                BitmapFactory.decodeByteArray(screenshotBytes, 0, screenshotBytes.size)?.asImageBitmap()
            }.getOrNull()
        } else {
            null
        }
    }

    val ecosystemList = remember(isFa) { MultiAppToolboxEngine.ecosystemCatalog(isFa) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Card 1: Live Target Screen Mirror & Broken-Touch Remote Input
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF0EA5E9).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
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
                        Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFa) {
                                "نمایشگر زنده صفحه گوشی دوم + کنترل گوشی تاچ‌شکسته (Bugjaeger)"
                            } else {
                                "Live Target Screen Mirror & Broken-Touch Control"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isFa) {
                                "گرفتن اسکرین‌شات زنده روی OTG، نمایش مشخصات باتری/رم/حافظه و ارسال دکمه‌های سخت‌افزاری یا لمس مختصات X,Y."
                            } else {
                                "Capture live screen over ADB OTG, inspect target battery/RAM telemetry & inject hardware keys or X,Y taps."
                            },
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 14.sp
                        )
                    }
                }

                if (!targetAdbReady) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isFa) {
                                "برای عکس‌برداری زنده و کنترل لمس، گوشی مقصد باید در حالت ADB OTG متصل باشد."
                            } else {
                                "Connect the target device in ADB OTG mode to mirror its screen and send inputs."
                            },
                            fontSize = 10.sp,
                            color = Color(0xFFFCD34D)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCaptureScreenAndTelemetry,
                        enabled = !isBusy && targetAdbReady,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isFa) "اسکرین‌شات + مشخصات زنده" else "Capture Screen + Info",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onSaveScreenshotToPictures,
                        enabled = !isBusy && screenshotBytes != null,
                        modifier = Modifier.weight(0.75f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isFa) "ذخیره PNG" else "Save PNG",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (targetTelemetryText.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = targetTelemetryText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFF7DD3FC),
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                if (decodedScreen != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = decodedScreen,
                            contentDescription = "Target Screen Mirror",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 380.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                }

                Text(
                    text = if (isFa) "کنترل سریع گوشی مقصد (کلید و ژست):" else "Quick Remote Keys & Gestures:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFBAE6FD)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Power" to "keyevent 26",
                        "Home" to "keyevent 3",
                        "Back" to "keyevent 4",
                        "Recents" to "keyevent 187",
                        "Vol+" to "keyevent 24",
                        "Vol-" to "keyevent 25",
                        "Enter" to "keyevent 66",
                        "Unlock Swipe" to "swipe 500 1600 500 500 280"
                    ).forEach { (label, cmd) ->
                        OutlinedButton(
                            onClick = { onSendRemoteInput(cmd) },
                            enabled = !isBusy && targetAdbReady,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(label, fontSize = 10.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = tapXInput,
                        onValueChange = { ch -> tapXInput = ch.filter { it.isDigit() }.take(4) },
                        label = { Text("X", fontSize = 10.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tapYInput,
                        onValueChange = { ch -> tapYInput = ch.filter { it.isDigit() }.take(4) },
                        label = { Text("Y", fontSize = 10.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val x = tapXInput.ifBlank { "540" }
                            val y = tapYInput.ifBlank { "1200" }
                            onSendRemoteInput("tap $x $y")
                        },
                        enabled = !isBusy && targetAdbReady,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0369A1)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isFa) "لمس X,Y" else "Tap", fontSize = 11.sp)
                    }
                }
            }
        }

        // Card 2: Live Logcat Viewer (aShell You)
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
                        Icons.Default.Terminal,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFa) "مانیتور زنده Logcat با فیلتر سطح و تگ (aShell You)" else "Live Logcat Viewer & Filter",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isFa) {
                                "خواندن، پاکسازی و خروجی‌گرفتن لاگ کرنل/برنامه‌های گوشی دوم برای خطایابی بوت‌لوپ و کرش APK."
                            } else {
                                "Inspect, filter by V/D/I/W/E priority or tag, clear buffer & export target logcat to Downloads."
                            },
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 14.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("V", "D", "I", "W", "E").forEach { lvl ->
                        val active = logcatPriority.equals(lvl, ignoreCase = true)
                        if (active) {
                            Button(
                                onClick = { onLogcatPriorityChange(lvl) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("*:$lvl", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onLogcatPriorityChange(lvl) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("*:$lvl", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = logcatFilter,
                    onValueChange = onLogcatFilterChange,
                    label = { Text(if (isFa) "فیلتر کلمه یا تگ (اختیاری)" else "Tag or keyword filter (optional)", fontSize = 11.sp) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onRefreshLogcat,
                        enabled = !isBusy && targetAdbReady,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isFa) "خواندن Logcat" else "Read Logcat", fontSize = 11.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onClearLogcat,
                        enabled = !isBusy && targetAdbReady,
                        modifier = Modifier.weight(0.7f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (isFa) "پاک" else "Clear", fontSize = 11.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onExportLogcat,
                        enabled = !isBusy && logcatText.isNotBlank(),
                        modifier = Modifier.weight(0.8f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (isFa) "خروجی .txt" else "Export", fontSize = 11.sp, maxLines = 1)
                    }
                }

                if (logcatText.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 260.dp)
                                .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp)
                        ) {
                            Text(
                                text = logcatText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                color = Color(0xFFA7F3D0),
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Card 4: Integrated Mobile-to-Mobile + External Flasher Ecosystem Capabilities
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isFa) {
                        "قابلیت‌های تلفیق‌شده از ابزارهای موبایل‌به‌موبایل و پروژه‌های تخصصی خارج فهرست"
                    } else {
                        "Integrated Capabilities from Mobile-to-Mobile & External Flasher Tools"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White
                )
                ecosystemList.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0B1120), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF60A5FA))
                            Text(item.originGroup, fontSize = 9.sp, color = Color(0xFF94A3B8))
                        }
                        Text(item.integratedFeature, fontSize = 10.sp, color = Color(0xFFCBD5E1), lineHeight = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun FirmwareParsersAndChecksumsCard(
    isFa: Boolean,
    isBusy: Boolean,
    parsedPackageReport: ParsedPackageReport?,
    onPickFirmwareOrKernelPackage: () -> Unit,
    onExtractPacEntry: (UnisocPacEntry) -> Unit,
    checksumReport: FileChecksumReport?,
    onPickFileForChecksum: () -> Unit,
    usbDescriptorReport: String,
    onInspectAttachedUsbDescriptors: () -> Unit,
    formatBytes: (Long) -> String
) {
    val clipboard = LocalClipboardManager.current

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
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
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = Color(0xFFC4B5FD),
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFa) {
                            "تحلیل‌گر پکیج (.ftf / .pac / AnyKernel3) + هش‌سنج + پورت USB"
                        } else {
                            "Firmware (.ftf / .pac / AnyKernel3) + Checksums + USB Descriptors"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                    Text(
                        text = if (isFa) {
                            "خواندن و استخراج پارتیشن‌های Unisoc .pac، تحلیل Sony .ftf/.sin، بررسی کرنل AnyKernel3، محاسبه هم‌زمان MD5/SHA1/SHA256/CRC32 و خواندن Descriptorهای پورت USB / UART."
                        } else {
                            "Parse & extract Unisoc .pac, inspect Sony .ftf/.sin & AnyKernel3 zips, compute MD5/SHA-1/SHA-256/CRC32 & dump live USB endpoints."
                        },
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 14.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onPickFirmwareOrKernelPackage,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isFa) "تحلیل .ftf / .pac / .zip" else "Inspect .ftf/.pac/.zip", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onPickFileForChecksum,
                    enabled = !isBusy,
                    modifier = Modifier.weight(0.9f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isFa) "تست هش MD5/SHA" else "Hash Checker", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            OutlinedButton(
                onClick = onInspectAttachedUsbDescriptors,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isFa) "بازرسی کامل سخت‌افزار USB / UART متصل (VID/PID & Endpoints)" else "Inspect Attached USB / UART Descriptors",
                    fontSize = 11.sp
                )
            }

            val report = parsedPackageReport
            if (report != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF6D28D9).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(report.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFDDD6FE))
                        Text(report.summary, fontSize = 10.sp, color = Color(0xFFA5B4FC))
                        report.details.forEach { line ->
                            Text(
                                text = "• $line",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                        if (report.pacEntries.isNotEmpty()) {
                            HorizontalDivider(color = Color(0xFF334155), modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = if (isFa) "فایل‌های داخل .pac (برای استخراج روی دانلود بزنید):" else "Unisoc PAC Partitions (tap Extract):",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF93C5FD)
                            )
                            report.pacEntries.filter { it.fileSize > 0L }.take(24).forEach { pacItem ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${pacItem.fileId} (${pacItem.fileName})",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatBytes(pacItem.fileSize),
                                            fontSize = 9.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onExtractPacEntry(pacItem) },
                                        enabled = !isBusy,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(if (isFa) "استخراج" else "Extract", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val chk = checksumReport
            if (chk != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${chk.fileName} (${formatBytes(chk.sizeBytes)} · ${chk.elapsedMs}ms)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color(0xFF34D399),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val txt = "File: ${chk.fileName}\nSize: ${chk.sizeBytes}\nMD5: ${chk.md5}\nSHA1: ${chk.sha1}\nSHA256: ${chk.sha256}\nCRC32: ${chk.crc32}"
                                        clipboard.setText(AnnotatedString(txt))
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(if (isFa) "کپی" else "Copy", fontSize = 9.sp)
                                }
                            }
                            Text("CRC32:  ${chk.crc32}", fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, color = Color(0xFFE2E8F0))
                            Text("MD5:    ${chk.md5}", fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, color = Color(0xFFE2E8F0))
                            Text("SHA1:   ${chk.sha1}", fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, color = Color(0xFFE2E8F0))
                            Text("SHA256: ${chk.sha256}", fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, color = Color(0xFF93C5FD))
                        }
                    }
                }
            }

            if (usbDescriptorReport.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = usbDescriptorReport,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            color = Color(0xFFFDE68A),
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }
    }
}
