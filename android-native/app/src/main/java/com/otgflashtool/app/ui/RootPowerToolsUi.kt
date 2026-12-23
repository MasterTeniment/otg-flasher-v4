package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.tools.BuildPropEngine
import com.otgflashtool.app.tools.BuildPropEntry
import com.otgflashtool.app.tools.BuildPropSource
import com.otgflashtool.app.tools.CustomRomRecoveryEngine
import com.otgflashtool.app.tools.DiscoveredPatchFile
import com.otgflashtool.app.tools.EcosystemCatalogEngine
import com.otgflashtool.app.tools.PatchCategory
import com.otgflashtool.app.tools.SamsungCscEngine
import com.otgflashtool.app.tools.SamsungRootCscReport
import com.otgflashtool.app.tools.SamsungShellCscReport

/**
 * Local ("this phone") + Rooted Samsung Change CSC suite.
 * Placed exclusively inside the Root tab per user request.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RootLocalCscCard(
    isFa: Boolean,
    isBusy: Boolean,
    hasHostPrivilegedRoot: Boolean,
    shizukuReady: Boolean,
    hostPassiveReport: SamsungShellCscReport,
    rootCscReport: SamsungRootCscReport?,
    targetCscInput: String,
    onTargetCscInputChange: (String) -> Unit,
    onInspectRootCsc: () -> Unit,
    onApplyRootCsc: (code: String, updateEfs: Boolean, useResetprop: Boolean, persistBoot: Boolean) -> Unit,
    onRestoreRootCsc: () -> Unit,
    onLaunchLocalPreconfigDirect: () -> Unit,
    onLaunchPreconfigShizuku: () -> Unit,
    onOpenDialerCode: (String) -> Unit,
    onRebootDeviceRoot: () -> Unit
) {
    var filterCallRecOnly by remember { mutableStateOf(false) }
    var updateEfsFiles by remember { mutableStateOf(true) }
    var applyResetprop by remember { mutableStateOf(true) }
    var persistAcrossBoots by remember { mutableStateOf(true) }
    var showApplyConfirm by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    val cleanCode = targetCscInput.trim().uppercase()
    val isCodeValid = cleanCode.length == 3 && cleanCode.all { it.isLetterOrDigit() }

    val visiblePresets = remember(filterCallRecOnly) {
        if (filterCallRecOnly) {
            SamsungCscEngine.presetCatalog.filter { it.callRecording }
        } else {
            SamsungCscEngine.presetCatalog
        }
    }
    val selectedPreset = remember(cleanCode) {
        SamsungCscEngine.presetCatalog.firstOrNull { it.code.equals(cleanCode, ignoreCase = true) }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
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
                    Icons.Default.Language,
                    contentDescription = null,
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isFa) {
                        "تغییر CSC همین گوشی (روت‌شده + محلی)"
                    } else {
                        "This Phone Change CSC (Rooted + Local)"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .background(
                            if (hasHostPrivilegedRoot) Color(0xFF065F46) else Color(0xFF1E293B),
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (hasHostPrivilegedRoot) Color(0xFF10B981) else Color(0xFF475569),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (hasHostPrivilegedRoot) {
                            if (isFa) "روت فعال" else "Root Ready"
                        } else {
                            if (isFa) "نیاز به روت / محلی" else "Local / Needs Root"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasHostPrivilegedRoot) Color(0xFFA7F3D0) else Color(0xFFCBD5E1)
                    )
                }
            }

            Text(
                text = if (isFa) {
                    "مخصوص تغییر CSC همین گوشی بدون نیاز به گوشی دوم یا کابل OTG. در حالت روت (Magisk / KernelSU / Shizuku Root) می‌توانید فایل‌های EFS را با بکاپ خودکار ویرایش کرده و resetprop زنده/دائمی اعمال کنید."
                } else {
                    "Change CSC directly on THIS phone without a second OTG device. With Root (su / Shizuku Root uid=0), backs up & updates /efs/imei CSC files and applies live/persistent resetprop overrides."
                },
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 16.sp
            )

            // Current Device Summary (Passive + Root Report)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val mfg = rootCscReport?.manufacturer?.ifBlank { hostPassiveReport.manufacturer } ?: hostPassiveReport.manufacturer
                    val model = rootCscReport?.model?.ifBlank { hostPassiveReport.model } ?: hostPassiveReport.model
                    val activeCsc = rootCscReport?.activeCsc?.ifBlank { hostPassiveReport.activeCsc } ?: hostPassiveReport.activeCsc
                    val omcVer = rootCscReport?.omcVersion?.ifBlank { hostPassiveReport.omcVersion } ?: hostPassiveReport.omcVersion
                    Text(
                        text = "$mfg $model · Active CSC: ${activeCsc.ifBlank { "N/A" }}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFE2E8F0)
                    )
                    if (omcVer.isNotBlank()) {
                        Text(
                            text = "OMC: $omcVer",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF93C5FD)
                        )
                    }
                    if (rootCscReport != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "EFS=${if (rootCscReport.efsPresent) "OK" else "NO"} · " +
                                    "mps=${rootCscReport.mpsCodeDat.ifBlank { "-" }} · " +
                                    "omcnw=${rootCscReport.omcnwCodeDat.ifBlank { "-" }} · " +
                                    "sales=${rootCscReport.salesCodeDat.ifBlank { "-" }} · " +
                                    "rp=${if (rootCscReport.hasResetprop) "yes" else "no"} · " +
                                    "persist=${if (rootCscReport.hasPersistentScript) "on" else "off"}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFF34D399),
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }

            // Firmware bundled CSCs discovered by Root scan
            if (rootCscReport != null && rootCscReport.availableFirmwareCscs.isNotEmpty()) {
                Text(
                    text = if (isFa) {
                        "کدهای CSC موجود داخل رام فعلی همین گوشی (${rootCscReport.availableFirmwareCscs.size} کد):"
                    } else {
                        "Bundled firmware CSCs on this device (${rootCscReport.availableFirmwareCscs.size}):"
                    },
                    fontSize = 11.sp,
                    color = Color(0xFF6EE7B7)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rootCscReport.availableFirmwareCscs.forEach { code ->
                        val active = cleanCode.equals(code, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFF059669) else Color(0xFF1E293B))
                                .border(1.dp, if (active) Color(0xFF34D399) else Color(0xFF475569), RoundedCornerShape(8.dp))
                                .clickable { onTargetCscInputChange(code) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = code,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Target CSC Input + Presets
            OutlinedTextField(
                value = targetCscInput,
                onValueChange = { onTargetCscInputChange(it.uppercase().take(3)) },
                label = { Text(if (isFa) "کد ۳ حرفی CSC مقصد (مثال: EGY، XSG، THR)" else "Target 3-letter CSC (e.g. EGY, XSG, THR)", fontSize = 11.sp) },
                textStyle = TextStyle(
                    textDirection = TextDirection.Ltr,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isFa) "پریست‌های محبوب Multi-CSC:" else "Popular Multi-CSC Presets:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE2E8F0)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (filterCallRecOnly) Color(0xFF065F46) else Color(0xFF1E293B))
                        .border(1.dp, if (filterCallRecOnly) Color(0xFF10B981) else Color(0xFF475569), RoundedCornerShape(8.dp))
                        .clickable { filterCallRecOnly = !filterCallRecOnly }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isFa) {
                            if (filterCallRecOnly) "فقط ضبط تماس ✓" else "فیلتر ضبط تماس"
                        } else {
                            if (filterCallRecOnly) "Call Rec Only ✓" else "Call Rec Filter"
                        },
                        fontSize = 10.sp,
                        color = if (filterCallRecOnly) Color(0xFFA7F3D0) else Color(0xFFCBD5E1)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                visiblePresets.forEach { preset ->
                    val active = cleanCode.equals(preset.code, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) Color(0xFF047857) else Color(0xFF1E293B).copy(alpha = 0.7f))
                            .border(1.dp, if (active) Color(0xFF34D399) else Color(0xFF334155), RoundedCornerShape(9.dp))
                            .clickable { onTargetCscInputChange(preset.code) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = buildString {
                                append(preset.code)
                                append(" · ")
                                append(if (isFa) preset.titleFa.substringBefore(" (") else preset.titleEn.substringBefore(" ("))
                                if (preset.callRecording) append(" · Rec")
                            },
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            if (selectedPreset != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${selectedPreset.code} [${selectedPreset.multiCscFamily}] — ${if (isFa) selectedPreset.noteFa else selectedPreset.noteEn}",
                        fontSize = 10.sp,
                        color = Color(0xFF93C5FD)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF1E293B))

            // Rooted Apply Options
            Text(
                text = if (isFa) "تنظیمات تغییر CSC با روت (همین گوشی):" else "Rooted CSC Change Options (This Phone):",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFE2E8F0)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { updateEfsFiles = !updateEfsFiles }) {
                    Checkbox(checked = updateEfsFiles, onCheckedChange = { updateEfsFiles = it })
                    Text(
                        text = if (isFa) "بکاپ خودکار و ویرایش /efs/imei/*code*.dat" else "Auto-backup & update /efs/imei/*code*.dat",
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { applyResetprop = !applyResetprop }) {
                    Checkbox(checked = applyResetprop, onCheckedChange = { applyResetprop = it })
                    Text(
                        text = if (isFa) "اعمال زنده با resetprop (Magisk/KernelSU)" else "Apply live override via resetprop",
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { persistAcrossBoots = !persistAcrossBoots }) {
                    Checkbox(checked = persistAcrossBoots, onCheckedChange = { persistAcrossBoots = it }, enabled = applyResetprop)
                    Text(
                        text = if (isFa) "ماندگار پس از ریبوت (service.d/98_otg_csc_spoof.sh)" else "Persist across reboots (service.d script)",
                        fontSize = 11.sp,
                        color = if (applyResetprop) Color(0xFFCBD5E1) else Color(0xFF64748B)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onInspectRootCsc,
                    enabled = !isBusy && hasHostPrivilegedRoot,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "خواندن EFS و رام" else "Inspect EFS", fontSize = 11.sp, maxLines = 1)
                }
                Button(
                    onClick = { showApplyConfirm = true },
                    enabled = !isBusy && hasHostPrivilegedRoot && isCodeValid && (updateEfsFiles || applyResetprop),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "اعمال CSC ($cleanCode)" else "Apply CSC ($cleanCode)", fontSize = 11.sp, maxLines = 1)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showRestoreConfirm = true },
                    enabled = !isBusy && hasHostPrivilegedRoot,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isFa) "بازگردانی بکاپ اصلی" else "Restore EFS Backup", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRebootDeviceRoot,
                    enabled = !isBusy && hasHostPrivilegedRoot,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "ریبوت سیستم" else "Reboot", fontSize = 11.sp, maxLines = 1)
                }
            }

            HorizontalDivider(color = Color(0xFF1E293B))

            // Local Non-Root Preconfig & Dialer Helpers (same phone)
            Text(
                text = if (isFa) "روش‌های محلی روی همین گوشی (بدون نیاز به گوشی دوم):" else "Local Methods on This Phone (No 2nd Device):",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFE2E8F0)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onLaunchLocalPreconfigDirect,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "باز کردن Preconfig" else "Open Preconfig", fontSize = 11.sp)
                }
                if (shizukuReady) {
                    OutlinedButton(
                        onClick = onLaunchPreconfigShizuku,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(if (isFa) "Preconfig با Shizuku" else "Preconfig (Shizuku)", fontSize = 11.sp)
                    }
                }
                OutlinedButton(
                    onClick = { onOpenDialerCode("*#0*#") },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("*#0*#", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { onOpenDialerCode("*#06#") },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (isFa) "IMEI (*#06#)" else "IMEI (*#06#)", fontSize = 11.sp)
                }
            }
        }
    }

    if (showApplyConfirm) {
        AlertDialog(
            onDismissRequest = { showApplyConfirm = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(28.dp)) },
            title = { Text(if (isFa) "تایید تغییر CSC همین گوشی به $cleanCode" else "Confirm Rooted CSC Change to $cleanCode", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    text = if (isFa) {
                        "پیش از هر تغییری از فایل‌های موجود /efs/imei/*code*.dat بکاپ کامل گرفته می‌شود. توجه: برای فعال شدن کامل تنظیمات منطقه‌ای (مثل ضبط تماس بومی)، کد $cleanCode باید داخل پکیج Multi-CSC رام فعلی (OJM/OLM/OXM) باشد."
                    } else {
                        "All existing /efs/imei/*code*.dat files will be backed up first. For full regional carrier features (e.g. native call recording), $cleanCode must be included in your installed Multi-CSC firmware."
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showApplyConfirm = false
                        onApplyRootCsc(cleanCode, updateEfsFiles, applyResetprop, persistAcrossBoots)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) { Text(if (isFa) "بکاپ و اعمال" else "Backup & Apply") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showApplyConfirm = false }) { Text(if (isFa) "انصراف" else "Cancel") }
            }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            title = { Text(if (isFa) "بازگردانی بکاپ اصلی CSC" else "Restore Original EFS CSC Backup", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    text = if (isFa) {
                        "فایل‌های اصلی EFS از مسیر /data/adb/otg_csc_backup بازگردانی می‌شوند و اسکریپت بوت CSC حذف خواهد شد."
                    } else {
                        "Restores original EFS CSC files from /data/adb/otg_csc_backup and removes the persistent CSC boot script."
                    },
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirm = false
                        onRestoreRootCsc()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) { Text(if (isFa) "بازگردانی" else "Restore") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRestoreConfirm = false }) { Text(if (isFa) "انصراف" else "Cancel") }
            }
        )
    }
}

/**
 * Categorized local Patch File Finder (SAF folder scan + optional Root deep scan).
 * Organizes existing user files by type (Bootloader/OEM, Root/Boot, dm-verity/AVB,
 * FRP/Lock Backups, Recovery/ROM, Modem/EFS/CSC, Unbrick, Other) without generating bypass exploits.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatchFileFinderCard(
    isFa: Boolean,
    isBusy: Boolean,
    hasHostPrivilegedRoot: Boolean,
    discoveredFiles: List<DiscoveredPatchFile>,
    onScanSafFolder: () -> Unit,
    onScanWithRoot: () -> Unit,
    onClearResults: () -> Unit,
    onComputeSha256: (DiscoveredPatchFile) -> Unit,
    onCopyPath: (String) -> Unit,
    onSendToQueue: (DiscoveredPatchFile) -> Unit,
    formatBytes: (Long) -> String
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var selectedCategory by remember { mutableStateOf(PatchCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var patchVisibleLimit by remember(selectedCategory, searchQuery, discoveredFiles) { mutableIntStateOf(15) }
    var pendingPatchTgUrl by remember { mutableStateOf<String?>(null) }

    val countsByCat = remember(discoveredFiles) {
        buildMap {
            put(PatchCategory.ALL, discoveredFiles.size)
            PatchCategory.entries.filter { it != PatchCategory.ALL }.forEach { cat ->
                put(cat, discoveredFiles.count { it.category == cat })
            }
        }
    }

    val filtered = remember(discoveredFiles, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        discoveredFiles.filter { item ->
            (selectedCategory == PatchCategory.ALL || item.category == selectedCategory) &&
                (q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.displayPath.lowercase().contains(q) ||
                    item.formatHint.lowercase().contains(q) ||
                    item.matchedTags.any { it.contains(q) })
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFF06B6D4).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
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
                    tint = Color(0xFF22D3EE),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isFa) "فایندر هوشمند و دسته‌بندی فایل‌های پچ" else "Categorized Patch File Finder",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                if (discoveredFiles.isNotEmpty()) {
                    Text(
                        text = "${filtered.size}/${discoveredFiles.size}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color(0xFF67E8F9)
                    )
                }
            }

            Text(
                text = if (isFa) {
                    "فایل‌های پچ، ایمیج و بکاپ موجود در حافظه را اسکن و در دسته‌های آنلاک بوت‌لودر/OEM، روت و Magisk/KernelSU، dm-verity/vbmeta، پشتیبان سرویس/FRP، ریکاوری/رام، مودم/EFS/CSC و آنبریک مرتب می‌کند. فقط فایل‌های خود کاربر شناسایی می‌شوند."
                } else {
                    "Scans and categorizes existing local patch, firmware, and backup files into Bootloader/OEM, Root/Boot, dm-verity/AVB, FRP/Lock Backups (authorized service only), Recovery/ROM, Modem/EFS/CSC, and Unbrick categories."
                },
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 16.sp
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onScanSafFolder,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "اسکن پوشه (بدون روت)" else "Scan Folder (SAF)", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onScanWithRoot,
                    enabled = !isBusy && hasHostPrivilegedRoot,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "اسکن عمیق روت" else "Root Deep Scan", fontSize = 11.sp, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = {
                    val profile = CustomRomRecoveryEngine.detectHostProfile(context)
                    val kw = searchQuery.trim().ifBlank { "patch OR vbmeta OR magisk OR KernelSU" }
                    pendingPatchTgUrl = EcosystemCatalogEngine.buildTelegramChannelSearchLink(profile, kw).url
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth().height(34.dp)
            ) {
                Icon(Icons.Default.Language, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isFa) "+ جستجوی پچ در کانال‌های تلگرام (t.me)" else "+ Search Patches in Telegram Channels (t.me)",
                    fontSize = 10.sp,
                    color = Color(0xFF38BDF8),
                    maxLines = 1
                )
            }

            if (pendingPatchTgUrl != null) {
                AlertDialog(
                    onDismissRequest = { pendingPatchTgUrl = null },
                    containerColor = Color(0xFF111827),
                    titleContentColor = Color.White,
                    textContentColor = Color(0xFFE2E8F0),
                    icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(26.dp)) },
                    title = {
                        Text(
                            text = if (isFa) "هشدار جستجو در کانال‌های تلگرام" else "Telegram Channel Search Warning",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    },
                    text = {
                        Text(
                            text = if (isFa) {
                                "فایل‌های کانال‌های تلگرام منبع غیررسمی هستند؛ پیش از فلش حتماً کدنام گوشی، بیت/ARB و چک‌سام SHA-256 فایل را بررسی کنید."
                            } else {
                                "Telegram channels are unofficial third-party sources; always verify device codename, Binary/ARB, and SHA-256 before flashing."
                            },
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val u = pendingPatchTgUrl
                                pendingPatchTgUrl = null
                                if (u != null && u.startsWith("https://")) {
                                    runCatching { uriHandler.openUri(u) }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                        ) {
                            Text(if (isFa) "متوجه شدم، باز کن" else "Open Search")
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { pendingPatchTgUrl = null }) {
                            Text(if (isFa) "انصراف" else "Cancel")
                        }
                    }
                )
            }

            if (discoveredFiles.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(if (isFa) "جستجو (vbmeta، unlock، magisk، frp، efs...)" else "Search (vbmeta, unlock, magisk, frp, efs...)", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PatchCategory.entries.forEach { cat ->
                        val count = countsByCat[cat] ?: 0
                        val active = selectedCategory == cat
                        val accent = Color(cat.colorHex)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent.copy(alpha = 0.25f) else Color(0xFF0F172A))
                                .border(
                                    1.dp,
                                    if (active) accent else Color(0xFF334155),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${if (isFa) cat.labelFa else cat.labelEn} ($count)",
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else Color(0xFFCBD5E1),
                                maxLines = 1
                            )
                        }
                    }
                }

                if (selectedCategory == PatchCategory.SECURITY_FRP_BACKUP) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF7F1D1D).copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (isFa) {
                                "توجه قانونی و فنی: این بخش فقط فایل‌های پشتیبان/سرویس موجود روی حافظه شما را پیدا و دسته‌بندی می‌کند و هیچ ابزار یا پیلود دور زدن قفل/FRP تولید نمی‌کند. فقط برای دستگاه‌های متعلق به خودتان یا تعمیر مجاز استفاده کنید."
                            } else {
                                "Notice: This finder only indexes existing local backup/service files. No FRP bypass exploits or payloads are generated. Use only for authorized repair on devices you own."
                            },
                            fontSize = 10.sp,
                            color = Color(0xFFFECACA),
                            lineHeight = 15.sp
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = if (isFa) "فایلی در این دسته/جستجو پیدا نشد." else "No files matched this category or query.",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filtered.take(patchVisibleLimit).forEach { item ->
                            val accent = Color(item.category.colorHex)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(accent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (isFa) item.category.labelFa else item.category.labelEn,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                        }
                                        Text(
                                            text = item.formatHint,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            color = Color(0xFF93C5FD)
                                        )
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            text = formatBytes(item.sizeBytes),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = item.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.displayPath,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            color = Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (item.sha256Short.isNotBlank()) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "SHA-256: ${item.sha256Short}",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.sp,
                                                color = Color(0xFF34D399)
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onCopyPath(item.displayPath) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isFa) "کپی مسیر" else "Copy", fontSize = 10.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onComputeSha256(item) },
                                            enabled = !isBusy,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("SHA-256", fontSize = 10.sp)
                                        }
                                        val canQueue = item.uri != null && (
                                            item.name.lowercase().endsWith(".img") ||
                                                item.name.lowercase().endsWith(".zip") ||
                                                item.name.lowercase().endsWith(".apk")
                                            )
                                        if (canQueue) {
                                            Button(
                                                onClick = { onSendToQueue(item) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (isFa) "ارسال به صف" else "Add to Queue", fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (filtered.size > patchVisibleLimit) {
                            val left = filtered.size - patchVisibleLimit
                            val step = left.coerceAtMost(20)
                            OutlinedButton(
                                onClick = { patchVisibleLimit += 20 },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isFa) {
                                        "نمایش $step فایل بعدی ($patchVisibleLimit از ${filtered.size})"
                                    } else {
                                        "Show $step more ($patchVisibleLimit of ${filtered.size})"
                                    },
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onClearResults,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isFa) "پاک کردن لیست اسکن" else "Clear Results", fontSize = 11.sp)
                }
            }
        }
    }
}

/**
 * Full build.prop & System Properties Manager (view, search, export, backup,
 * live resetprop override, reversible Magisk/KernelSU system.prop module, and legacy RW edit).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildPropManagerCard(
    isFa: Boolean,
    isBusy: Boolean,
    hasHostPrivilegedRoot: Boolean,
    selectedSource: BuildPropSource,
    onSelectSource: (BuildPropSource) -> Unit,
    entries: List<BuildPropEntry>,
    onLoadSource: (BuildPropSource) -> Unit,
    onBackupAllProps: () -> Unit,
    onExportPropsSaf: () -> Unit,
    onApplyResetprop: (String, String) -> Unit,
    onSaveSystemlessModuleProp: (String, String) -> Unit,
    onEditLegacyDirect: (String, String) -> Unit,
    onRemoveSystemlessModule: () -> Unit,
    onCopyPropLine: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var editingKey by remember { mutableStateOf<String?>(null) }
    var draftKey by remember { mutableStateOf("") }
    var draftValue by remember { mutableStateOf("") }
    var showEditorDialog by remember { mutableStateOf(false) }

    val filtered = remember(entries, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) entries
        else entries.filter { it.key.lowercase().contains(q) || it.value.lowercase().contains(q) }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFFF59E0B).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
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
                    Icons.Default.Settings,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isFa) "ویرایشگر و مدیریت build.prop" else "build.prop Inspector & Editor",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${filtered.size}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Color(0xFFFCD34D)
                )
            }

            Text(
                text = if (isFa) {
                    "خواندن و جستجوی build.prop / getprop حتی بدون روت، به‌همراه بکاپ، خروجی فایل و ویرایش ایمن با resetprop یا ماژول Systemless (سازگار با اندروید ۱۰ تا ۱۷ و پارتیشن‌های EROFS / Read-Only)."
                } else {
                    "Inspect & export build.prop / getprop even without root. With Root, modify safely via live resetprop, a reversible Magisk/KernelSU system.prop module (Android 10–17 EROFS safe), or legacy RW edit with auto-backup."
                },
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 16.sp
            )

            // Source switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BuildPropSource.entries.forEach { src ->
                    val active = selectedSource == src
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) Color(0xFFD97706) else Color(0xFF0F172A))
                            .border(1.dp, if (active) Color(0xFFFBBF24) else Color(0xFF334155), RoundedCornerShape(9.dp))
                            .clickable {
                                onSelectSource(src)
                                onLoadSource(src)
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isFa) src.labelFa else src.labelEn,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else Color(0xFFCBD5E1),
                            maxLines = 1
                        )
                    }
                }
            }

            // Action row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { onLoadSource(selectedSource) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "بارگذاری" else "Load", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = {
                        editingKey = null
                        draftKey = ""
                        draftValue = ""
                        showEditorDialog = true
                    },
                    enabled = !isBusy && hasHostPrivilegedRoot,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "افزودن کلید" else "Add Prop", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onExportPropsSaf,
                    enabled = !isBusy && entries.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFa) "خروجی .prop" else "Export", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onBackupAllProps,
                    enabled = !isBusy && hasHostPrivilegedRoot,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (isFa) "بکاپ روت" else "Backup All", fontSize = 11.sp)
                }
            }

            // Quick tweak presets
            Text(
                text = if (isFa) "کلیدهای پرکاربرد (برای ویرایش سریع لمس کنید):" else "Quick Tweak Presets (tap to edit):",
                fontSize = 10.sp,
                color = Color(0xFF94A3B8)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BuildPropEngine.commonPresets.forEach { preset ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B).copy(alpha = 0.7f))
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
                            .clickable {
                                editingKey = preset.key
                                draftKey = preset.key
                                draftValue = entries.firstOrNull { it.key == preset.key }?.value ?: preset.suggestedValue
                                showEditorDialog = true
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isFa) preset.titleFa else preset.titleEn,
                            fontSize = 10.sp,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }
            }

            // Search box
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(if (isFa) "جستجوی کلید یا مقدار (ro.csc، density، model، hal3...)" else "Filter key or value (ro.csc, density, model...)", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Property list
            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (isFa) {
                            "روی دکمه «بارگذاری» بزنید تا لیست پراپرتی‌های ${selectedSource.labelFa} نمایش داده شود."
                        } else {
                            "Tap Load to inspect ${selectedSource.labelEn}."
                        },
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    itemsIndexed(items = filtered, key = { idx, item -> "${item.key}#$idx" }) { _, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.key,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = Color(0xFFFCD34D),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.value.ifBlank { "(empty)" },
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = Color(0xFFE2E8F0),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onCopyPropLine("${item.key}=${item.value}") },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(14.dp))
                            }
                            IconButton(
                                onClick = {
                                    editingKey = item.key
                                    draftKey = item.key
                                    draftValue = item.value
                                    showEditorDialog = true
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            if (hasHostPrivilegedRoot) {
                OutlinedButton(
                    onClick = onRemoveSystemlessModule,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isFa) "حذف ماژول otg_buildprop_tweaks (بازگشت به کارخانه)" else "Remove Systemless build.prop Module",
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    if (showEditorDialog) {
        val keyValid = BuildPropEngine.isValidPropKey(draftKey)
        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            title = {
                Text(
                    text = if (editingKey != null) {
                        if (isFa) "ویرایش build.prop" else "Edit Property"
                    } else {
                        if (isFa) "افزودن کلید build.prop" else "Add Property"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftKey,
                        onValueChange = { draftKey = it },
                        label = { Text(if (isFa) "کلید (مثال: ro.sf.lcd_density)" else "Property Key", fontSize = 11.sp) },
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftValue,
                        onValueChange = { draftValue = it },
                        label = { Text(if (isFa) "مقدار جدید" else "New Value", fontSize = 11.sp) },
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (isFa) {
                            "روش اعمال را انتخاب کنید (روی اندروید ۱۰ تا ۱۷ پیشنهاد می‌شود از ماژول Systemless یا resetprop زنده استفاده کنید):"
                        } else {
                            "Choose apply mode (on Android 10–17 EROFS/AVB, Systemless Module or live resetprop is recommended):"
                        },
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8)
                    )
                    if (!hasHostPrivilegedRoot) {
                        Text(
                            text = if (isFa) "⚠️ برای اعمال تغییرات، ابتدا دسترسی روت یا Shizuku Root را فعال کنید." else "⚠️ Enable Root or Shizuku Root to apply changes.",
                            fontSize = 10.sp,
                            color = Color(0xFFFCD34D)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                showEditorDialog = false
                                onSaveSystemlessModuleProp(draftKey.trim(), draftValue)
                            },
                            enabled = !isBusy && hasHostPrivilegedRoot && keyValid,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isFa) "ذخیره در ماژول Systemless (ایمن و دائمی)" else "Save to Systemless Module (Safe & Persistent)", fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                showEditorDialog = false
                                onApplyResetprop(draftKey.trim(), draftValue)
                            },
                            enabled = !isBusy && hasHostPrivilegedRoot && keyValid,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isFa) "اعمال فوری در حافظه (resetprop زنده)" else "Apply Live Now (resetprop)", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                showEditorDialog = false
                                onEditLegacyDirect(draftKey.trim(), draftValue)
                            },
                            enabled = !isBusy && hasHostPrivilegedRoot && keyValid,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isFa) "ویرایش مستقیم /system/build.prop (قدیمی)" else "Direct /system/build.prop Edit (Legacy RW)", fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showEditorDialog = false }) {
                    Text(if (isFa) "بستن" else "Close")
                }
            }
        )
    }
}
