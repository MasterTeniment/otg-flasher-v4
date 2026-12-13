package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.root.RootStatusInfo
import com.otgflashtool.app.tools.ExtractedBootTarResult
import com.otgflashtool.app.tools.HostRootRestoreProbe
import com.otgflashtool.app.tools.StockPackageInspectSummary

data class StockSlotSummary(
    val name: String,
    val sizeBytes: Long
)

@Composable
fun StockRestoreAndPatchSection(
    isFa: Boolean,
    isBusy: Boolean,
    hasHostPrivilegedRoot: Boolean,
    rootStatus: RootStatusInfo,
    hostUnrootProbe: HostRootRestoreProbe?,
    onProbeRootAndBackupState: () -> Unit,
    // Patched AP & Clean Install Odin Router
    blFile: StockSlotSummary?,
    officialApFile: StockSlotSummary?,
    patchedApFile: StockSlotSummary?,
    cpFile: StockSlotSummary?,
    cscFile: StockSlotSummary?,
    officialApInspect: StockPackageInspectSummary?,
    patchedApInspect: StockPackageInspectSummary?,
    extractedBootTar: ExtractedBootTarResult?,
    onPickStockSlotFile: (String) -> Unit,
    onClearStockSlotFile: (String) -> Unit,
    onExtractBootTarFromAp: () -> Unit,
    onLaunchRootManager: () -> Unit,
    onRoutePackageToFlashTab: (usePatchedAp: Boolean) -> Unit,
    // Self-Device Clean Unroot / Custom ROM <-> Stock ROM
    selfBootFile: StockSlotSummary?,
    selfStockRomZip: StockSlotSummary?,
    selfOptionalMagiskZip: StockSlotSummary?,
    onPickSelfRestoreFile: (String) -> Unit,
    onClearSelfRestoreFile: (String) -> Unit,
    onExecuteCleanSelfRestore: (
        targetPartition: String,
        useMagiskBackup: Boolean,
        wipeModulesAndDataAdb: Boolean,
        wipeDalvikAndCache: Boolean,
        rebootToRecovery: Boolean
    ) -> Unit,
    formatBytes: (Long) -> String
) {
    var bootloaderAckChecked by remember { mutableStateOf(false) }
    var selfRestoreAckChecked by remember { mutableStateOf(false) }
    var targetBootPartition by remember { mutableStateOf("boot") }
    var useMagiskBackup by remember(hostUnrootProbe) {
        mutableStateOf(hostUnrootProbe?.magiskBackupsFound?.isNotEmpty() == true)
    }
    var wipeModules by remember { mutableStateOf(true) }
    var wipeCacheDalvik by remember { mutableStateOf(true) }
    var rebootRecovery by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // 1) Mandatory Bootloader Unlock & Anti-Brick Warning Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF451A03).copy(alpha = 0.55f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.75f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(22.dp))
                    Text(
                        text = if (isFa) {
                            "هشدار مهم آنلاک بوت‌لودر (Bootloader Unlock Warning)"
                        } else {
                            "Important Bootloader Unlock Warning"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFFFCD34D)
                    )
                }
                Text(
                    text = if (isFa) {
                        "• فلش کردن AP پچ‌شده (Magisk/KernelSU)، بازگشت بین کاستوم رام و رام استوک روت‌شده، یا تغییر بوت مستلزم «باز بودن قفل Bootloader (OEM Unlock)» است.\n" +
                            "• اگر Bootloader قفل باشد و AP پچ‌شده را فلش کنید، دستگاه روی خطای Custom Binary Blocked متوقف می‌شود!\n" +
                            "• ⚠️ هرگز تا زمانی که AP پچ‌شده یا فایل تغییریافته روی گوشی است، Bootloader را دوباره قفل (Relock) نکنید (باعث بریک فوری می‌شود).\n" +
                            "• برای تغییر بین کاستوم رام و رام رسمی، حتماً از CSC معمولی (کلین اینستال) استفاده کنید نه HOME_CSC، و پیش از شروع حساب گوگل/سامسونگ را حذف کنید تا FRP نشود."
                    } else {
                        "• Flashing a Patched AP, custom boot/init_boot, or switching Custom ROM <-> Rooted Stock REQUIRES an Unlocked Bootloader (OEM Unlock enabled).\n" +
                            "• Never relock the bootloader while Magisk/Patched AP is installed (causes instant dm-verity soft-brick).\n" +
                            "• Use full wipe CSC (NOT HOME_CSC) when switching between Custom ROM and Stock ROM, and remove Google/Samsung accounts first to avoid FRP."
                    },
                    fontSize = 11.sp,
                    color = Color(0xFFFEF3C7),
                    lineHeight = 17.sp
                )
            }
        }

        // 2) Built-In Root Checker Clarifier + Live Probe Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    if (hasHostPrivilegedRoot) Color(0xFF10B981).copy(alpha = 0.6f) else Color(0xFF3B82F6).copy(alpha = 0.45f),
                    RoundedCornerShape(16.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (hasHostPrivilegedRoot) Icons.Default.CheckCircle else Icons.Default.Security,
                        contentDescription = null,
                        tint = if (hasHostPrivilegedRoot) Color(0xFF34D399) else Color(0xFF60A5FA),
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFa) "بررسی خودکار روت داخلی (بدون نیاز به Root Checker)" else "Built-in Root Checker (No External App Needed)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isFa) {
                                "آیا نیاز به نصب Root Checker جداگانه هست؟ خیر! همین برنامه وضعیت کامل روت (uid=0 / Magisk / KernelSU / APatch)، بکاپ‌های استوک و ماژول‌ها را چک می‌کند."
                            } else {
                                "Do you need a separate Root Checker app? No! Full root, Magisk/KernelSU, boot backup & slot detection is built right here."
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 15.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    val readout = when {
                        hostUnrootProbe != null -> if (isFa) hostUnrootProbe.summaryFa else hostUnrootProbe.summaryEn
                        hasHostPrivilegedRoot -> "Root Active: ${rootStatus.suManager} (${rootStatus.suVersion}) · slot=${rootStatus.activeSlot.ifBlank { "A-only" }}"
                        else -> if (isFa) "برای بررسی بکاپ‌های استوک و وضعیت روت این گوشی دکمه زیر را بزنید." else "Tap below to probe host root status and stock backups."
                    }
                    Text(
                        text = readout,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = if (hasHostPrivilegedRoot) Color(0xFF6EE7B7) else Color(0xFF93C5FD),
                        lineHeight = 15.sp
                    )
                }

                Button(
                    onClick = onProbeRootAndBackupState,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFa) "تست روت داخلی + اسکن بکاپ‌های استوک گوشی" else "Run Built-In Root Checker & Scan Stock Backups",
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 3) Samsung Clean Install Stock OR Rooted Stock via Patched AP Router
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
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = Color(0xFF22D3EE), modifier = Modifier.size(21.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFa) {
                                "رام استوک کامل و هدایت به AP پچ‌شده (Clean Install روت‌شده)"
                            } else {
                                "Stock ROM Clean Install & Patched AP Router"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isFa) {
                                "بهترین روش بازگشت از کاستوم رام به رام استوک، یا ارتقاء به رام رسمی کامل همراه با روت دائمی بدون از بین رفتن کیفیت."
                            } else {
                                "Clean transition from Custom ROM -> Official Stock ROM or Rooted Stock ROM using extracted + Magisk-patched AP."
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 15.sp
                        )
                    }
                }

                // 4-file picker rows
                StockSlotPickerRow(
                    label = if (isFa) "BL (Bootloader)" else "BL (Bootloader)",
                    file = blFile,
                    onPick = { onPickStockSlotFile("BL") },
                    onClear = { onClearStockSlotFile("BL") },
                    formatBytes = formatBytes,
                    accent = Color(0xFF60A5FA)
                )
                StockSlotPickerRow(
                    label = if (isFa) "AP رسمی (برای استخراج boot یا استوک)" else "Official AP (.tar/.md5)",
                    file = officialApFile,
                    onPick = { onPickStockSlotFile("AP_OFFICIAL") },
                    onClear = { onClearStockSlotFile("AP_OFFICIAL") },
                    formatBytes = formatBytes,
                    accent = Color(0xFF34D399)
                )
                if (officialApInspect != null) {
                    Text(
                        text = if (isFa) officialApInspect.summaryFa else officialApInspect.summaryEn,
                        fontSize = 10.sp,
                        color = Color(0xFF93C5FD),
                        lineHeight = 14.sp
                    )
                }

                // Extract Boot TAR + Launch Magisk row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onExtractBootTarFromAp,
                        enabled = !isBusy && officialApFile != null,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isFa) "استخراج boot.tar برای Magisk" else "Extract boot.tar for Magisk",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onLaunchRootManager,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isFa) "باز کردن Magisk" else "Open Magisk",
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }

                if (extractedBootTar != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF064E3B).copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(9.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (isFa) "آماده پچ در Magisk ✅ (${extractedBootTar.outputFileName})" else "Ready for Magisk Patching ✅",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF34D399)
                            )
                            Text(
                                text = "${extractedBootTar.savedPathLabel} · ${formatBytes(extractedBootTar.outputSizeBytes)} · [${extractedBootTar.extractedEntries.joinToString(", ")}]",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFFA7F3D0),
                                lineHeight = 14.sp
                            )
                            Text(
                                text = if (isFa) {
                                    "حالا در Magisk گزینه Install -> Select and Patch a File را زده و این فایل را پچ کنید، سپس فایل خروجی `magisk_patched-*.tar` را در کادر پایین انتخاب کنید."
                                } else {
                                    "Open Magisk -> Install -> Select and Patch a File on this tar, then pick `magisk_patched-*.tar` below."
                                },
                                fontSize = 10.sp,
                                color = Color(0xFFE2E8F0),
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                StockSlotPickerRow(
                    label = if (isFa) "AP پچ‌شده (magisk_patched_*.tar)" else "Patched AP (magisk_patched_*.tar)",
                    file = patchedApFile,
                    onPick = { onPickStockSlotFile("AP_PATCHED") },
                    onClear = { onClearStockSlotFile("AP_PATCHED") },
                    formatBytes = formatBytes,
                    accent = Color(0xFF10B981)
                )
                if (patchedApInspect != null) {
                    Text(
                        text = if (isFa) patchedApInspect.summaryFa else patchedApInspect.summaryEn,
                        fontSize = 10.sp,
                        color = Color(0xFF6EE7B7),
                        lineHeight = 14.sp
                    )
                }

                StockSlotPickerRow(
                    label = if (isFa) "CP (مودم/بیس‌بند)" else "CP (Modem)",
                    file = cpFile,
                    onPick = { onPickStockSlotFile("CP") },
                    onClear = { onClearStockSlotFile("CP") },
                    formatBytes = formatBytes,
                    accent = Color(0xFFFBBF24)
                )
                StockSlotPickerRow(
                    label = if (isFa) "CSC معمولی (توصیه‌شده برای Clean Install)" else "CSC (Recommended for Clean Install)",
                    file = cscFile,
                    onPick = { onPickStockSlotFile("CSC") },
                    onClear = { onClearStockSlotFile("CSC") },
                    formatBytes = formatBytes,
                    accent = Color(0xFFC084FC)
                )
                if (cscFile != null && cscFile.name.contains("home_csc", ignoreCase = true)) {
                    Text(
                        text = if (isFa) {
                            "⚠️ هشدار: شما HOME_CSC انتخاب کرده‌اید! هنگام برگشت از کاستوم رام یا روت کامل، به جای آن از فایل CSC_... استفاده کنید تا کلین اینستال شود و گوشی روی آرم گیر نکند."
                        } else {
                            "⚠️ HOME_CSC preserves old userdata — select regular CSC_... instead for Clean Install."
                        },
                        fontSize = 10.sp,
                        color = Color(0xFFFCA5A5),
                        lineHeight = 14.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { bootloaderAckChecked = !bootloaderAckChecked }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = bootloaderAckChecked,
                        onCheckedChange = { bootloaderAckChecked = it }
                    )
                    Text(
                        text = if (isFa) {
                            "تایید می‌کنم قفل Bootloader گوشی باز است و برای جلوگیری از FRP حساب گوگل/سامسونگ حذف شده."
                        } else {
                            "I confirm Bootloader is unlocked (for Patched AP) & accounts are removed (Anti-FRP)."
                        },
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 15.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onRoutePackageToFlashTab(true) },
                        enabled = !isBusy && patchedApFile != null && bootloaderAckChecked,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isFa) "هدایت AP پچ‌شده به تب فلش (استوک روت‌شده)" else "Route Patched AP -> Flash Tab",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { onRoutePackageToFlashTab(false) },
                        enabled = !isBusy && officialApFile != null,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isFa) "هدایت رام استوک تمیز" else "Route Clean Stock",
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 4) Self-Device Clean Unroot & Custom ROM -> Stock / Rooted Stock Restoration
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, tint = Color(0xFFC084FC), modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFa) {
                                "Clean Unroot و نصب رام استوک روی همین گوشی روت‌شده"
                            } else {
                                "Self Clean Unroot & Stock ROM Restoration (Rooted Host)"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isFa) {
                                "بازگردانی پارتیشن boot/init_boot استوک، پاک‌سازی ماژول‌های Magisk/KSU، یا صف‌بندی رام استوک ZIP (حتی با Magisk برای استوک روت‌شده) از طریق همین اپلیکیشن!"
                            } else {
                                "Restore clean stock boot/init_boot, clean modules, or queue Stock ROM ZIP (+ optional Magisk ZIP) directly on this rooted host."
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 15.sp
                        )
                    }
                }

                if (!hasHostPrivilegedRoot) {
                    Text(
                        text = if (isFa) {
                            "برای اجرای مستقیم روی خودِ گوشی، روت یا Shizuku Root (Sui) باید فعال باشد."
                        } else {
                            "Enable Root Opt-In or Shizuku Sui at the top to execute directly on this host phone."
                        },
                        fontSize = 11.sp,
                        color = Color(0xFFFCD34D)
                    )
                }

                // Target partition selector (boot / init_boot / recovery)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("boot", "init_boot", "recovery").forEach { part ->
                        SubSectionButton(
                            selected = targetBootPartition == part,
                            label = part,
                            onClick = { targetBootPartition = part },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { useMagiskBackup = !useMagiskBackup },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = useMagiskBackup,
                        onCheckedChange = { useMagiskBackup = it }
                    )
                    Text(
                        text = if (isFa) {
                            "بازگردانی از بکاپ خودکار استوک Magisk (${hostUnrootProbe?.magiskBackupsFound?.size ?: 0} بکاپ پیدا شد)"
                        } else {
                            "Restore from Magisk automatic stock backup (${hostUnrootProbe?.magiskBackupsFound?.size ?: 0} found)"
                        },
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0)
                    )
                }

                if (!useMagiskBackup) {
                    StockSlotPickerRow(
                        label = if (isFa) "ایمیج استوک $targetBootPartition (.img / .lz4)" else "Stock $targetBootPartition image (.img / .lz4)",
                        file = selfBootFile,
                        onPick = { onPickSelfRestoreFile("SELF_BOOT") },
                        onClear = { onClearSelfRestoreFile("SELF_BOOT") },
                        formatBytes = formatBytes,
                        accent = Color(0xFF60A5FA)
                    )
                }

                HorizontalDivider(color = Color(0xFF1E293B))

                StockSlotPickerRow(
                    label = if (isFa) "اختیاری: فایل رام استوک ZIP (برای بازگشت از کاستوم رام)" else "Optional: Stock ROM Recovery ZIP",
                    file = selfStockRomZip,
                    onPick = { onPickSelfRestoreFile("SELF_ROM_ZIP") },
                    onClear = { onClearSelfRestoreFile("SELF_ROM_ZIP") },
                    formatBytes = formatBytes,
                    accent = Color(0xFF34D399)
                )
                StockSlotPickerRow(
                    label = if (isFa) "اختیاری: فایل Magisk.zip/.apk (اگر می‌خواهید استوک روت‌شده شود)" else "Optional: Magisk ZIP/APK (for Rooted Stock)",
                    file = selfOptionalMagiskZip,
                    onPick = { onPickSelfRestoreFile("SELF_MAGISK_ZIP") },
                    onClear = { onClearSelfRestoreFile("SELF_MAGISK_ZIP") },
                    formatBytes = formatBytes,
                    accent = Color(0xFFC084FC)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { wipeModules = !wipeModules },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = wipeModules, onCheckedChange = { wipeModules = it })
                    Text(
                        text = if (isFa) "پاک‌سازی کامل ماژول‌ها و بقایای روت در /data/adb (توصیه‌شده برای Unroot تمیز)" else "Wipe /data/adb modules & root traces (Clean Unroot)",
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { wipeCacheDalvik = !wipeCacheDalvik },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = wipeCacheDalvik, onCheckedChange = { wipeCacheDalvik = it })
                    Text(
                        text = if (isFa) "پاک‌سازی Cache و Dalvik هنگام صف ریکاوری" else "Wipe Cache & Dalvik in Recovery Script",
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { rebootRecovery = !rebootRecovery },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = rebootRecovery, onCheckedChange = { rebootRecovery = it })
                    Text(
                        text = if (isFa) "ریبوت خودکار به Recovery در پایان" else "Reboot to Recovery automatically when ready",
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selfRestoreAckChecked = !selfRestoreAckChecked },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = selfRestoreAckChecked, onCheckedChange = { selfRestoreAckChecked = it })
                    Text(
                        text = if (isFa) {
                            "تایید می‌کنم فایل‌ها دقیقاً متعلق به همین مدل گوشی هستند و بکاپ EFS/IMEI گرفته‌ام."
                        } else {
                            "I confirm these files match this exact model and EFS/IMEI is backed up."
                        },
                        fontSize = 11.sp,
                        color = Color(0xFFFCD34D)
                    )
                }

                val hasActionTarget = useMagiskBackup || selfBootFile != null || selfStockRomZip != null
                Button(
                    onClick = {
                        onExecuteCleanSelfRestore(
                            targetBootPartition,
                            useMagiskBackup,
                            wipeModules,
                            wipeCacheDalvik,
                            rebootRecovery
                        )
                    },
                    enabled = !isBusy && hasHostPrivilegedRoot && hasActionTarget && selfRestoreAckChecked,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9333EA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFa) "اجرای Clean Unroot / بازگشت به استوک روی این گوشی" else "Execute Clean Unroot / Stock Restore",
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StockSlotPickerRow(
    label: String,
    file: StockSlotSummary?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    formatBytes: (Long) -> String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
            .border(1.dp, if (file != null) accent.copy(alpha = 0.6f) else Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontSize = 10.sp, color = accent, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (file != null) "${file.name} (${formatBytes(file.sizeBytes)})" else "—",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = if (file != null) Color.White else Color(0xFF64748B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (file != null) {
            IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
            }
        }
        OutlinedButton(
            onClick = onPick,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.height(30.dp)
        ) {
            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("...", fontSize = 11.sp)
        }
    }
}
