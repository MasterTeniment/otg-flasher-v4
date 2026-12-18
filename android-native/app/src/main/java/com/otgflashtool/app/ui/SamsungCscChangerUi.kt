package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.i18n.AppStrings
import com.otgflashtool.app.protocol.SamsungAtDeviceInfo
import com.otgflashtool.app.tools.SamsungCscEngine
import com.otgflashtool.app.tools.SamsungShellCscReport

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SamsungZeroRootCscCard(
    s: AppStrings,
    isFa: Boolean,
    isBusy: Boolean,
    samAtReady: Boolean,
    canSwitchSamsungToAtModem: Boolean,
    samAtInfo: SamsungAtDeviceInfo?,
    samCscCode: String,
    onSamCscCodeChange: (String) -> Unit,
    onSwitchToSamsungAtModem: () -> Unit,
    onReadSamAtInfo: () -> Unit,
    onChangeSamCsc: (String) -> Unit,
    onRebootSamAt: () -> Unit,
    hostPassiveReport: SamsungShellCscReport,
    shellCscReport: SamsungShellCscReport?,
    shizukuReady: Boolean,
    adbOtgReady: Boolean,
    onInspectShellCsc: () -> Unit,
    onLaunchPreconfig: () -> Unit,
    onOpenDialerCode: (String) -> Unit
) {
    var pendingSamCscConfirm by remember { mutableStateOf(false) }
    var filterCallRecOnly by remember { mutableStateOf(false) }

    val selectedPreset = remember(samCscCode) {
        SamsungCscEngine.presetCatalog.firstOrNull {
            it.code.equals(samCscCode.trim(), ignoreCase = true)
        }
    }

    val visiblePresets = remember(filterCallRecOnly) {
        if (filterCallRecOnly) {
            SamsungCscEngine.presetCatalog.filter { it.callRecording }
        } else {
            SamsungCscEngine.presetCatalog
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card 1: Target Samsung OTG USB AT Modem CSC Changer (No Root, No PC)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.2.dp, Color(0xFF06B6D4).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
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
                        tint = Color(0xFF22D3EE),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isFa) {
                            "تغییر CSC سامسونگ بدون روت (Change CSC)"
                        } else {
                            "Samsung Zero-Root Change CSC (No Root / No PC)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF10B981).copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isFa) "بدون روت" else "Zero-Root",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF34D399)
                        )
                    }
                }

                Text(
                    text = s.samCscCardDesc,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    lineHeight = 17.sp
                )

                // Connection status + 1-tap ADB -> AT Modem switcher
                when {
                    samAtReady -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF064E3B).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isFa) {
                                    "پورت مودم AT سامسونگ (USB OTG) آماده اجرای دستور تغییر CSC است."
                                } else {
                                    "Samsung AT Modem port (USB OTG) is bound and ready."
                                },
                                fontSize = 11.sp,
                                color = Color(0xFFA7F3D0)
                            )
                        }
                    }

                    canSwitchSamsungToAtModem -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF78350F).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isFa) {
                                    "گوشی سامسونگ الان روی کانال ADB متصل شده است. برای ارسال دستورات AT+PRECONFG تغییر CSC، نشست فعلی را به مودم AT سامسونگ تغییر دهید:"
                                } else {
                                    "Samsung phone is currently bound on ADB. Switch the active OTG link to Samsung AT Modem (CDC-ACM) for AT+PRECONFG:"
                                },
                                fontSize = 11.sp,
                                color = Color(0xFFFDE68A),
                                lineHeight = 16.sp
                            )
                            Button(
                                onClick = onSwitchToSamsungAtModem,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isFa) "اتصال مستقیم به مودم AT سامسونگ" else "Switch OTG Session to AT Modem",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isFa) {
                                    "راهنمای اتصال OTG برای تغییر CSC بدون روت:\n" +
                                        "۱. گوشی مقصد سامسونگ را روشن با کابل OTG به این گوشی وصل کنید (حالت USB روی انتقال فایل/MTP یا شارژ+مودم باشد).\n" +
                                        "۲. اگر مودم AT پاسخ نداد یا خطای ERROR داد، روی گوشی مقصد کد *#0*# را شماره‌گیری کنید تا پورت تست AT باز شود."
                                } else {
                                    "Zero-Root OTG Guide:\n" +
                                        "1. Connect the powered-on Samsung phone over OTG (MTP/Modem USB mode).\n" +
                                        "2. If AT+PRECONFG returns ERROR on newer security patches, open *#0*# Test Mode on the target Samsung dialer."
                                },
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                if (samAtInfo != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF082F49).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF06B6D4).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val infoText = buildList {
                                if (samAtInfo.model.isNotBlank()) add("Model: ${samAtInfo.model}")
                                if (samAtInfo.cscCode.isNotBlank()) add("Active CSC: ${samAtInfo.cscCode}")
                                if (samAtInfo.carrierGroup.isNotBlank()) add("Group: ${samAtInfo.carrierGroup}")
                                if (samAtInfo.pdaVersion.isNotBlank()) add("FW: ${samAtInfo.pdaVersion}")
                                if (samAtInfo.serialNumber.isNotBlank()) add("SN: ${samAtInfo.serialNumber}")
                            }.joinToString(" · ").ifBlank { samAtInfo.rawLines.take(2).joinToString(" | ") }
                            Text(
                                text = infoText.ifBlank { "Samsung AT Modem Ready" },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color(0xFF67E8F9)
                            )
                            if (samAtInfo.supportedCscs.isNotEmpty()) {
                                Text(
                                    text = if (isFa) {
                                        "کدهای CSC خوانده‌شده از مودم (${samAtInfo.supportedCscs.size}):"
                                    } else {
                                        "Supported CSCs detected from modem (${samAtInfo.supportedCscs.size}):"
                                    },
                                    fontSize = 10.sp,
                                    color = Color(0xFFBAE6FD)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    samAtInfo.supportedCscs.forEach { code ->
                                        val isChosen = samCscCode.trim().equals(code, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isChosen) Color(0xFF0891B2) else Color(0xFF0F172A)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isChosen) Color(0xFF22D3EE) else Color(0xFF334155),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable { onSamCscCodeChange(code) }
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
                        }
                    }
                }

                // Target 3-letter CSC input + Popular Presets
                OutlinedTextField(
                    value = samCscCode,
                    onValueChange = onSamCscCodeChange,
                    label = { Text(s.samCscCodeLabel, fontSize = 11.sp, maxLines = 1) },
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
                        text = if (isFa) {
                            "کدهای آماده Multi-CSC:"
                        } else {
                            "Popular Multi-CSC Presets:"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFE2E8F0)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (filterCallRecOnly) Color(0xFF065F46) else Color(0xFF1E293B)
                            )
                            .border(
                                1.dp,
                                if (filterCallRecOnly) Color(0xFF10B981) else Color(0xFF475569),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { filterCallRecOnly = !filterCallRecOnly }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isFa) {
                                if (filterCallRecOnly) "فقط دارای ضبط تماس ✓" else "فیلتر ضبط تماس 🎙️"
                            } else {
                                if (filterCallRecOnly) "Call Recording Only ✓" else "Filter Call Rec"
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
                        val active = samCscCode.trim().equals(preset.code, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) Color(0xFF0E7490) else Color(0xFF1E293B).copy(alpha = 0.7f)
                                )
                                .border(
                                    1.dp,
                                    if (active) Color(0xFF22D3EE) else Color(0xFF334155),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSamCscCodeChange(preset.code) }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = buildString {
                                    append(preset.code)
                                    append(" · ")
                                    append(if (isFa) preset.titleFa.substringBefore(" (") else preset.titleEn.substringBefore(" ("))
                                    if (preset.callRecording) append(" 🎙️")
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
                            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = buildString {
                                append(selectedPreset.code)
                                append(" [")
                                append(selectedPreset.multiCscFamily)
                                append("] — ")
                                append(if (isFa) selectedPreset.noteFa else selectedPreset.noteEn)
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF93C5FD),
                            lineHeight = 16.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReadSamAtInfo,
                        enabled = samAtReady,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.samCscReadInfoBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { pendingSamCscConfirm = true },
                        enabled = samAtReady && samCscCode.trim().length == 3,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.samCscChangeBtn, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = onRebootSamAt,
                    enabled = samAtReady,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.samCscRebootBtn, fontSize = 11.sp)
                }
            }
        }

        // Card 2: Zero-Root Host / Target ADB & Shizuku CSC Inspector + Secret Preconfig Menu Launcher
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
                        text = if (isFa) {
                            "ابزار CSC همین گوشی و منوی مخفی Preconfig (Shizuku / ADB بدون روت)"
                        } else {
                            "Device CSC Reader & Hidden Preconfig Launcher (Shizuku / ADB)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }

                // Always show read-only Host CSC summary so user immediately sees their phone's CSC info!
                val displayReport = shellCscReport ?: hostPassiveReport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = buildString {
                                append(displayReport.manufacturer.ifBlank { "Device" })
                                if (displayReport.model.isNotBlank()) append(" ${displayReport.model}")
                                append(" · CSC: ${displayReport.activeCsc.ifBlank { "N/A" }}")
                                if (displayReport.countryIso.isNotBlank()) append(" (${displayReport.countryIso})")
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFE2E8F0)
                        )
                        if (displayReport.omcVersion.isNotBlank()) {
                            Text(
                                text = "OMC: ${displayReport.omcVersion}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFF93C5FD)
                            )
                        }
                        if (displayReport.omcResPath.isNotBlank()) {
                            Text(
                                text = "Path: ${displayReport.omcResPath}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        Text(
                            text = if (isFa) {
                                "منبع: ${displayReport.sourceLabel}"
                            } else {
                                "Source: ${displayReport.sourceLabel}"
                            },
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                if (shellCscReport != null && shellCscReport.availableFirmwareCscs.isNotEmpty()) {
                    Text(
                        text = if (isFa) {
                            "کدهای CSC موجود در پارتیشن فعلی دستگاه (${shellCscReport.availableFirmwareCscs.size} کد — ضربه بزنید تا انتخاب شود):"
                        } else {
                            "CSC profiles bundled inside firmware (${shellCscReport.availableFirmwareCscs.size} codes — tap to select):"
                        },
                        fontSize = 11.sp,
                        color = Color(0xFFC4B5FD)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        shellCscReport.availableFirmwareCscs.forEach { code ->
                            val isSelected = samCscCode.trim().equals(code, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFF6D28D9) else Color(0xFF1E293B))
                                    .border(
                                        1.dp,
                                        if (isSelected) Color(0xFFA78BFA) else Color(0xFF475569),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSamCscCodeChange(code) }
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

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onInspectShellCsc,
                        enabled = !isBusy && (shizukuReady || adbOtgReady),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isFa) {
                                if (adbOtgReady) "خواندن CSC و لیست رام (ADB OTG)" else "خواندن CSC و لیست رام (Shizuku)"
                            } else {
                                if (adbOtgReady) "Read Firmware CSCs (OTG ADB)" else "Read Firmware CSCs (Shizuku)"
                            },
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = onLaunchPreconfig,
                        enabled = !isBusy && (shizukuReady || adbOtgReady),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isFa) "باز کردن منوی تغییر CSC (Preconfig)" else "Open Hidden CSC Preconfig Menu",
                            fontSize = 11.sp
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF1E293B))

                Text(
                    text = if (isFa) {
                        "کدهای کمکی شماره‌گیر سامسونگ (بدون روت):\n• *#0*# : ورود به حالت تست AT برای تغییر CSC با کابل OTG\n• *#272*IMEI# : باز کردن مستقیم انتخابگر CSC روی مدل‌های پشتیبانی‌شده (ابتدا *#06# را بزنید تا IMEI کپی شود)"
                    } else {
                        "Zero-Root Samsung Dialer Helpers:\n• *#0*# : Enable Test Mode AT port for OTG CSC change\n• *#272*IMEI# : Open native CSC selector on supported builds (dial *#06# first to get IMEI)"
                    },
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    lineHeight = 16.sp
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenDialerCode("*#0*#") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(text = if (isFa) "شماره‌گیر *#0*#" else "Dial *#0*#", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onOpenDialerCode("*#06#") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(text = if (isFa) "نمایش IMEI (*#06#)" else "Check IMEI (*#06#)", fontSize = 11.sp)
                    }
                }
            }
        }
    }

    if (pendingSamCscConfirm) {
        val cscClean = samCscCode.trim().uppercase()
        AlertDialog(
            onDismissRequest = { pendingSamCscConfirm = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            title = { Text(s.samCscConfirmTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = { Text(s.samCscConfirmBody(cscClean), fontSize = 12.sp, lineHeight = 19.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingSamCscConfirm = false
                        onChangeSamCsc(cscClean)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2))
                ) {
                    Text(s.fastbootOemConfirmBtn)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingSamCscConfirm = false }) {
                    Text(s.closeBtn)
                }
            }
        )
    }
}
