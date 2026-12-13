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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.Color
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
import com.otgflashtool.app.protocol.LowLevelChipsetProbeResult
import com.otgflashtool.app.tools.AppManagerAndKnoxEngine
import com.otgflashtool.app.tools.BootloopDiagnosisResult
import com.otgflashtool.app.tools.InstalledPackageItem
import com.otgflashtool.app.tools.KnoxDiagnosticReport
import com.otgflashtool.app.tools.MtkScatterPartition
import com.otgflashtool.app.tools.PayloadInspectResult
import com.otgflashtool.app.tools.PayloadPartitionInfo
import com.otgflashtool.app.tools.RawProgramStep
import com.otgflashtool.app.tools.VitalBackupSummary
import com.otgflashtool.app.usb.DetectedProtocol

@Composable
fun ProToolkitSection(
    isFa: Boolean,
    isBusy: Boolean,
    onTargetOtg: Boolean,
    onTargetOtgChange: (Boolean) -> Unit,
    // 1) Samsung Knox & KG Toolkit
    knoxReport: KnoxDiagnosticReport?,
    onInspectKnox: () -> Unit,
    onApplyKnoxSpoof: (Boolean) -> Unit,
    onRevertKnoxSpoof: () -> Unit,
    // 2) Payload.bin Dumper & Vital Anti-IMEI Backup
    payloadResult: PayloadInspectResult?,
    onPickPayloadSource: () -> Unit,
    onExtractPayloadPartition: (PayloadPartitionInfo) -> Unit,
    vitalBackupSummary: VitalBackupSummary?,
    onRunVitalBackup: () -> Unit,
    // 3) Qualcomm EDL & MTK BROM
    lowLevelProbe: LowLevelChipsetProbeResult?,
    edlStorageReport: String,
    edlRawSteps: List<RawProgramStep>,
    mtkScatterParts: List<MtkScatterPartition>,
    onUploadFirehose: () -> Unit,
    onProbeFirehoseStorage: (String) -> Unit,
    onPickRawProgramXml: () -> Unit,
    onSyncMtkBrom: () -> Unit,
    onRebootMtkPreloader: () -> Unit,
    onPickMtkScatter: () -> Unit,
    // 4) Split APK Installer & Smart Debloater
    debloatPackages: List<InstalledPackageItem>,
    onInstallSplitBundle: () -> Unit,
    onScanPackages: (Boolean, String) -> Unit,
    onDebloatPackage: (String) -> Unit,
    onRestorePackage: (String) -> Unit,
    // 5) Bootloop Analyzer & Shop Diagnostics
    bootloopDiagnosis: BootloopDiagnosisResult?,
    shopDiagReport: String,
    onRunBootloopAnalyzer: () -> Unit,
    onRunShopDiagnostics: () -> Unit,
    formatBytes: (Long) -> String
) {
    val clipboard = LocalClipboardManager.current
    var knoxPersistBoot by remember { mutableStateOf(true) }
    var showKnoxSpoofConfirm by remember { mutableStateOf(false) }
    var pkgSearch by remember { mutableStateOf("") }
    var includeSystemPkgs by remember { mutableStateOf(true) }
    var selectedBloatBrand by remember { mutableStateOf("Samsung") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Target Scope Switcher Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isFa) "مقصد ابزارهای پیشرفته (Knox / Payload / Split APK / عیب‌یابی):" else "Pro Toolkit Target Scope:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.White
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onTargetOtg) {
                        Button(
                            onClick = { onTargetOtgChange(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isFa) "گوشی دوم (OTG)" else "2nd Phone (OTG)", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { onTargetOtgChange(false) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isFa) "این گوشی (Root/Shizuku)" else "This Phone (Root/Shizuku)", fontSize = 11.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onTargetOtgChange(true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isFa) "گوشی دوم (OTG)" else "2nd Phone (OTG)", fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onTargetOtgChange(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isFa) "این گوشی (Root/Shizuku)" else "This Phone (Root/Shizuku)", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // 1) SAMSUNG KNOX 0x1 -> 0x0 RUNTIME SPOOFER & KG INSPECTOR
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFFC084FC), modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isFa) "تنظیم و بررسی Knox (0x1 → 0x0 سیستمی) و KG State" else "Samsung Knox (0x1 → 0x0 OS Runtime) & KG Inspector",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1B4B).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF7C3AED).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = if (isFa) {
                            "شفافیت فنی: فیوز سخت‌افزاری Knox روی تراشه (در صفحه Download Mode) یک‌بارمصرف است و هیچ نرم‌افزاری نمی‌تواند سخت‌افزار آن را 0x0 کند؛ اما این ابزار به‌صورت قدرتمند با resetprop + سرویس بوت Magisk وضعیت Knox داخل سیستم‌عامل اندروید و برنامه‌ها (Samsung Health، Verified Boot و پراپرتی‌های warranty_bit) را به 0x0 تغییر داده و هر زمان بخواهید به حالت قبل برمی‌گرداند."
                        } else {
                            "Technical note: The physical SoC eFuse in Download Mode is one-time hardware-blown. This suite uses root resetprop + persistent Magisk service.d boot script to spoof OS runtime Knox/warranty_bit & Verified Boot properties back to 0x0/green for apps, with 1-tap revert."
                        },
                        fontSize = 10.sp,
                        color = Color(0xFFE9D5FF),
                        lineHeight = 15.sp
                    )
                }

                if (knoxReport != null) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = knoxReport.rawDetails,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = if (knoxReport.warrantyBit == "0") Color(0xFF34D399) else Color(0xFFFCD34D)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = knoxPersistBoot, onCheckedChange = { knoxPersistBoot = it })
                    Text(
                        text = if (isFa) "ثبت دائمی در بوت (/data/adb/service.d/99_otg_knox_spoof.sh)" else "Persist across reboots (/data/adb/service.d)",
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onInspectKnox,
                        enabled = !isBusy,
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Text(if (isFa) "اسکن Knox" else "Read Knox", fontSize = 11.sp, maxLines = 1)
                    }
                    Button(
                        onClick = { showKnoxSpoofConfirm = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text(if (isFa) "تغییر به 0x0 (Spoof)" else "Spoof 0x0 (Root)", fontSize = 11.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onRevertKnoxSpoof,
                        enabled = !isBusy,
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Text(if (isFa) "بازگشت 0x1" else "Revert", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        // 2) PAYLOAD.BIN DUMPER & ANTI-IMEI VITAL BACKUP
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isFa) "استخراج payload.bin رام‌های OTA + بکاپ ضدپرش IMEI" else "AOSP payload.bin Dumper & Anti-IMEI Vital Backup",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White
                )

                Button(
                    onClick = onRunVitalBackup,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFa) "بکاپ تک‌کلیکی EFS / NVRAM / Modemst + تایید SHA-256" else "1-Tap Anti-IMEI Backup (EFS/NVRAM + SHA-256)",
                        fontSize = 11.sp
                    )
                }

                if (vitalBackupSummary != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Saved: ${vitalBackupSummary.backupDir}\n" +
                                vitalBackupSummary.entries.joinToString("\n") { "${it.first}.img -> ${it.second.take(18)}..." },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF34D399)
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF1E293B))

                OutlinedButton(
                    onClick = onPickPayloadSource,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = payloadResult?.let { "${it.sourceName} (${it.partitions.size} parts)" }
                            ?: (if (isFa) "انتخاب payload.bin یا رام OTA ZIP برای استخراج" else "Pick payload.bin or Full OTA ZIP"),
                        fontSize = 11.sp
                    )
                }

                if (payloadResult != null) {
                    val priority = listOf("boot", "init_boot", "recovery", "vendor_boot", "vbmeta", "dtbo")
                    val ordered = payloadResult.partitions.sortedBy {
                        val idx = priority.indexOf(it.name)
                        if (idx >= 0) idx else 100
                    }.take(16)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ordered.forEach { part ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${part.name}.img", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                                    Text("${formatBytes(part.sizeBytes)} · ${part.operations.size} ops", fontSize = 10.sp, color = Color(0xFF94A3B8))
                                }
                                Button(
                                    onClick = { onExtractPayloadPartition(part) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isFa) "استخراج" else "Extract", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3) QUALCOMM EDL (SAHARA/FIREHOSE) & MEDIATEK BROM (SCATTER)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Usb, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isFa) "موتور آنبریک چیپست (Qualcomm EDL Firehose + MTK BROM)" else "Chipset Unbrick Engine (Qualcomm EDL + MTK BROM)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }

                Text(
                    text = lowLevelProbe?.let { "${it.headline} — ${it.chipName}" }
                        ?: (if (isFa) "گوشی را در حالت EDL 9008 یا MTK BROM با OTG وصل کنید (یا فایل‌های XML/Scatter را بررسی کنید)." else "Connect EDL 9008 or MTK BROM over OTG (or inspect XML/Scatter files)."),
                    fontSize = 11.sp,
                    color = if (lowLevelProbe != null) Color(0xFF34D399) else Color(0xFF94A3B8)
                )

                val isEdl = lowLevelProbe?.protocol == DetectedProtocol.EDL_9008
                val isMtk = lowLevelProbe?.protocol == DetectedProtocol.MTK_BROM

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onUploadFirehose,
                        enabled = !isBusy && isEdl,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isFa) "آپلود Firehose 9008" else "Upload Firehose", fontSize = 10.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onProbeFirehoseStorage("ufs") },
                        enabled = !isBusy && isEdl,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isFa) "تست حافظه UFS/eMMC" else "Probe UFS/eMMC", fontSize = 10.sp, maxLines = 1)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPickRawProgramXml,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("rawprogram.xml (${edlRawSteps.size})", fontSize = 10.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onSyncMtkBrom,
                        enabled = !isBusy && isMtk,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isFa) "سینک MTK BROM" else "Sync MTK BROM", fontSize = 10.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onPickMtkScatter,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Scatter (${mtkScatterParts.size})", fontSize = 10.sp, maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = onRebootMtkPreloader,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isFa) "ریبوت مدیاتک به MTK Preloader / BROM" else "Reboot MediaTek to Preloader / BROM",
                        fontSize = 11.sp,
                        color = Color(0xFFFBBF24),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (edlStorageReport.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(edlStorageReport, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = Color(0xFFFCD34D))
                        }
                    }
                }

                if (mtkScatterParts.isNotEmpty()) {
                    Text(
                        text = mtkScatterParts.take(8).joinToString(" · ") { "${it.partitionName}(${it.startAddr})" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Color(0xFF93C5FD)
                    )
                }
                if (edlRawSteps.isNotEmpty()) {
                    Text(
                        text = edlRawSteps.take(8).joinToString(" · ") { "${it.label}[LUN${it.lun}]" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Color(0xFFA5F3FC)
                    )
                }
            }
        }

        // 4) SPLIT APK INSTALLER & SMART DEBLOATER WITH UNDO
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF06B6D4).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isFa) "نصب‌کننده Split APK (.xapk / .apks) + دبلوات هوشمند (با Undo)" else "Split APK Installer (.xapk/.apks) & Smart Debloater",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White
                )

                Button(
                    onClick = onInstallSplitBundle,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFa) "انتخاب و نصب بسته .apks / .xapk / .apkm / .apk" else "Pick & Install .apks / .xapk / .apkm / .apk",
                        fontSize = 11.sp
                    )
                }

                HorizontalDivider(color = Color(0xFF1E293B))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Samsung", "Xiaomi", "Universal").forEach { b ->
                        val sel = selectedBloatBrand == b
                        if (sel) {
                            Button(
                                onClick = { selectedBloatBrand = b },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(b, fontSize = 10.sp)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { selectedBloatBrand = b },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(b, fontSize = 10.sp)
                            }
                        }
                    }
                }

                AppManagerAndKnoxEngine.SAFE_DEBLOAT_PRESETS
                    .filter { it.brand == selectedBloatBrand }
                    .forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isFa) preset.labelFa else preset.labelEn, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(preset.packageName, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color(0xFF94A3B8))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { onRestorePackage(preset.packageName) },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("Undo", fontSize = 9.sp)
                                }
                                Button(
                                    onClick = { onDebloatPackage(preset.packageName) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text(if (isFa) "حذف" else "Remove", fontSize = 9.sp)
                                }
                            }
                        }
                    }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = pkgSearch,
                        onValueChange = { pkgSearch = it },
                        label = { Text(if (isFa) "جستجوی پکیج..." else "Search package...", fontSize = 11.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onScanPackages(includeSystemPkgs, pkgSearch) },
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                debloatPackages.take(15).forEach { pkg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0B1220), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = pkg.packageName + if (pkg.disabled) " [disabled]" else "",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = if (pkg.disabled) Color(0xFFFBBF24) else Color(0xFFE2E8F0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { onRestorePackage(pkg.packageName) },
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("Undo", fontSize = 9.sp)
                            }
                            Button(
                                onClick = { onDebloatPackage(pkg.packageName) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }
            }
        }

        // 5) BOOTLOOP ROOT-CAUSE ANALYZER & SHOP HARDWARE DIAGNOSTICS
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isFa) "تحلیل علت Bootloop و تست سلامت تعمیرگاهی" else "Bootloop Analyzer & Shop Hardware Diagnostics",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRunBootloopAnalyzer,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isFa) "تحلیل علت Bootloop" else "Bootloop Analyzer", fontSize = 11.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onRunShopDiagnostics,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isFa) "تست باتری / UFS / KG" else "Shop Diagnostics", fontSize = 11.sp, maxLines = 1)
                    }
                }

                if (bootloopDiagnosis != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isFa) bootloopDiagnosis.headlineFa else bootloopDiagnosis.headlineEn,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFFFBBF24)
                            )
                            bootloopDiagnosis.causes.forEach { c ->
                                Text("• $c", fontSize = 11.sp, color = Color.White)
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = bootloopDiagnosis.evidenceSnippet,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }

                if (shopDiagReport.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = shopDiagReport,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = Color(0xFFA5F3FC),
                                    lineHeight = 14.sp
                                )
                                OutlinedButton(
                                    onClick = { clipboard.setText(AnnotatedString(shopDiagReport)) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text(if (isFa) "کپی گزارش" else "Copy Report", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showKnoxSpoofConfirm) {
        AlertDialog(
            onDismissRequest = { showKnoxSpoofConfirm = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFA855F7), modifier = Modifier.size(30.dp)) },
            title = { Text(if (isFa) "تایید تغییر وضعیت Knox به 0x0" else "Confirm OS Runtime Knox Spoof (0x0)", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    text = if (isFa) {
                        "با استفاده از resetprop (در گوشی روت‌شده با Magisk/KernelSU) مقادیر warranty_bit و verifiedbootstate داخل اندروید به 0x0 / green تنظیم می‌شوند. فیوز سخت‌افزاری Download Mode تغییر نمی‌کند."
                    } else {
                        "Uses Magisk/KernelSU resetprop to spoof warranty_bit=0 and verifiedbootstate=green in Android runtime. Physical hardware eFuse in Download Mode remains unchanged."
                    },
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showKnoxSpoofConfirm = false
                        onApplyKnoxSpoof(knoxPersistBoot)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                ) {
                    Text(if (isFa) "اعمال 0x0" else "Apply Spoof")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showKnoxSpoofConfirm = false }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }
}
