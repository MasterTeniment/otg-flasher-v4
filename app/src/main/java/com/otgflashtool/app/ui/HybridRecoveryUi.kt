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
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.tools.HybridCapabilitySnapshot
import com.otgflashtool.app.tools.HybridModuleTab
import com.otgflashtool.app.tools.HybridPowerTarget
import com.otgflashtool.app.tools.HybridTargetScope
import com.otgflashtool.app.tools.MagiskModuleEntry

@Composable
fun HybridRecoverySection(
    isFa: Boolean,
    isBusy: Boolean,
    scope: HybridTargetScope,
    onScopeChange: (HybridTargetScope) -> Unit,
    snapshot: HybridCapabilitySnapshot,
    discoveredPartitions: List<String>,
    mountReport: String,
    magiskModules: List<MagiskModuleEntry>,
    onProbeCapabilities: () -> Unit,
    onInstallApkHybrid: () -> Unit,
    onPatchAndFlashVbmeta: () -> Unit,
    onOpenQueueTab: () -> Unit,
    onOpenAdbFastbootTab: () -> Unit,
    onOpenTerminalTab: () -> Unit,
    onWipeAppCachesNoRoot: () -> Unit,
    onWipeCacheAndDalvik: () -> Unit,
    onWipeDataFactoryReset: () -> Unit,
    onLoadPartitions: () -> Unit,
    onBackupPartitions: (List<String>) -> Unit,
    onBackupUserApksNoRoot: () -> Unit,
    onInspectMountsAndSlots: () -> Unit,
    onSwitchAbSlot: (String) -> Unit,
    onLoadMagiskModules: () -> Unit,
    onToggleMagiskModule: (String, Boolean) -> Unit,
    onDisableAllModules: () -> Unit,
    onFixSelinuxContexts: () -> Unit,
    onRescueLockscreenDb: () -> Unit,
    onExecutePowerAction: (HybridPowerTarget) -> Unit
) {
    var activeModule by remember { mutableStateOf(HybridModuleTab.INSTALL) }
    var showFactoryResetConfirm by remember { mutableStateOf(false) }
    var showLockscreenConfirm by remember { mutableStateOf(false) }
    var pendingPowerConfirm by remember { mutableStateOf<HybridPowerTarget?>(null) }

    val selectedPartitions = remember {
        mutableStateListOf("boot", "init_boot", "recovery", "vendor_boot", "vbmeta")
    }
    val defaultPresetPartitions = listOf("boot", "init_boot", "recovery", "vendor_boot", "vbmeta", "dtbo", "persist", "efs")
    val partitionChoices = remember(discoveredPartitions) {
        (defaultPresetPartitions + discoveredPartitions).distinct()
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFF97316).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Build,
                    contentDescription = null,
                    tint = Color(0xFFFB923C),
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFa) {
                            "کاستوم ریکاوری تلفیقی (TWRP + OrangeFox + SHRP + PBRP + CWM)"
                        } else {
                            "Unified Hybrid Custom Recovery Suite"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                    Text(
                        text = if (isFa) {
                            "اجرای قابلیت‌های ریکاوری حتی روی گوشی‌های بدون کاستوم ریکاوری (از طریق ADB، FastbootD، Shizuku یا Root)"
                        } else {
                            "Run recovery tools even on stock phones without TWRP (via Stock ADB, FastbootD, Shizuku or Root)"
                        },
                        fontSize = 10.sp,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 14.sp
                    )
                }
            }

            // Scope Switcher: Target OTG vs Host Local
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HybridTargetScope.values().forEach { targetOption ->
                    val sel = scope == targetOption
                    val lbl = if (isFa) targetOption.labelFa else targetOption.labelEn
                    if (sel) {
                        Button(
                            onClick = { onScopeChange(targetOption) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(lbl, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onScopeChange(targetOption) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(lbl, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Environment Status Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF020617), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = snapshot.environmentLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (snapshot.hasPrivilegedShell || snapshot.hasFastboot || snapshot.hasStockAdbOrShizuku) {
                            Color(0xFF34D399)
                        } else {
                            Color(0xFFFBBF24)
                        }
                    )
                    Text(
                        text = "Slot=${snapshot.activeSlot} · SELinux=${snapshot.selinuxMode} · Dynamic=${snapshot.dynamicPartitions}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Color(0xFF93C5FD)
                    )
                    Text(
                        text = snapshot.availableActionsSummary,
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 15.sp
                    )
                }
            }

            Button(
                onClick = onProbeCapabilities,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isFa) "اسکن زنده قابلیت‌های ریکاوری دستگاه" else "Probe Live Recovery Capabilities",
                    fontSize = 11.sp
                )
            }

            // Hybrid Module Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HybridModuleTab.values().forEach { mod ->
                    val sel = activeModule == mod
                    val lbl = if (isFa) mod.labelFa else mod.labelEn
                    if (sel) {
                        Button(
                            onClick = { activeModule = mod },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2410C)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(lbl, fontSize = 11.sp, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { activeModule = mod },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(lbl, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF1E293B))

            when (activeModule) {
                HybridModuleTab.INSTALL -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isFa) {
                                "نصب و فلش تلفیقی (بدون نیاز به TWRP برای APK و vbmeta/Fastboot):"
                            } else {
                                "Hybrid Install & Flash (works on stock phones without TWRP for APK & Fastboot):"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )

                        Button(
                            onClick = onInstallApkHybrid,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "نصب APK (ADB روی گوشی دوم یا Shizuku روی این گوشی)" else "Install APK (Target ADB / Host Shizuku)",
                                fontSize = 11.sp
                            )
                        }

                        Button(
                            onClick = onPatchAndFlashVbmeta,
                            enabled = !isBusy && snapshot.hasFastboot,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) {
                                    "پچ vbmeta (حذف dm-verity / AVB) و فلش در Fastboot"
                                } else {
                                    "Patch vbmeta.img (Disable dm-verity/AVB) & Flash"
                                },
                                fontSize = 11.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenQueueTab,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isFa) "صف ZIP / IMG (Flashify)" else "Multi-Queue ZIP/IMG", fontSize = 10.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenAdbFastbootTab,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isFa) "Sideload / Fastboot .img" else "Sideload / Fastboot", fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }

                HybridModuleTab.WIPE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isFa) {
                                "پاک‌سازی تلفیقی (از پاک کردن کش بدون روت تا فرمت کامل Fastboot/Recovery):"
                            } else {
                                "Unified Wipe Engine (from no-root stock cache trim to Fastboot/Recovery wipes):"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )

                        Button(
                            onClick = onWipeAppCachesNoRoot,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "پاک‌سازی کش همه برنامه‌ها (بدون روت / بدون TWRP)" else "Wipe All App Caches (No Root / No TWRP)",
                                fontSize = 11.sp
                            )
                        }

                        Button(
                            onClick = onWipeCacheAndDalvik,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "پاک‌سازی Cache و Dalvik/ART (TWRP / Root / Fastboot)" else "Wipe Cache & Dalvik/ART",
                                fontSize = 11.sp
                            )
                        }

                        Button(
                            onClick = { showFactoryResetConfirm = true },
                            enabled = !isBusy && scope == HybridTargetScope.TARGET_OTG,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "فرمت Data / ریست کارخانه (Fastboot / Recovery)" else "Format Data / Factory Reset (Target)",
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                HybridModuleTab.BACKUP -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isFa) {
                                "بکاپ Nandroid بدون نیاز به TWRP (دامپ پارتیشن‌ها با dd یا بکاپ APK برنامه‌ها بدون روت):"
                            } else {
                                "No-TWRP Backup Suite (raw dd partition backup or no-root APK backup):"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )

                        Button(
                            onClick = onBackupUserApksNoRoot,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "بکاپ فایل APK برنامه‌های نصب‌شده (بدون روت)" else "Backup Installed User APKs (No Root)",
                                fontSize = 11.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onLoadPartitions,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "دریافت لیست پارتیشن‌های /dev/block/by-name" else "Scan Live Partitions (/dev/block/by-name)",
                                fontSize = 11.sp
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            partitionChoices.forEach { part ->
                                val checked = selectedPartitions.contains(part)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                                        .border(
                                            1.dp,
                                            if (checked) Color(0xFF34D399) else Color(0xFF1E293B),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(end = 8.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChk ->
                                            if (isChk) {
                                                if (!selectedPartitions.contains(part)) selectedPartitions.add(part)
                                            } else {
                                                selectedPartitions.remove(part)
                                            }
                                        }
                                    )
                                    Text(part, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.White)
                                }
                            }
                        }

                        Button(
                            onClick = { onBackupPartitions(selectedPartitions.toList()) },
                            enabled = !isBusy && selectedPartitions.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) {
                                    "بکاپ ${selectedPartitions.size} پارتیشن انتخاب‌شده (بدون TWRP)"
                                } else {
                                    "Backup ${selectedPartitions.size} Selected Partitions"
                                },
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                HybridModuleTab.MOUNT_SLOTS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onInspectMountsAndSlots,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "بررسی زنده Mount، فضای پارتیشن‌ها و اسلات A/B" else "Inspect Live Mounts, Storage & A/B Slots",
                                fontSize = 11.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSwitchAbSlot("a") },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isFa) "تغییر به Slot A" else "Set Active Slot A", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { onSwitchAbSlot("b") },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isFa) "تغییر به Slot B" else "Set Active Slot B", fontSize = 11.sp)
                            }
                        }

                        if (mountReport.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = mountReport,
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

                HybridModuleTab.RESCUE_TOOLS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isFa) {
                                "ابزارهای تلفیقی OrangeFox / SkyHawk (SHRP) / PitchBlack:"
                            } else {
                                "OrangeFox / SHRP / PBRP Rescue Toolbox:"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )

                        Button(
                            onClick = onLoadMagiskModules,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "خواندن ماژول‌های Magisk / KernelSU" else "Load Magisk / KernelSU Modules",
                                fontSize = 11.sp
                            )
                        }

                        if (magiskModules.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                magiskModules.forEach { mod ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mod.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("${mod.id} · ${mod.version}", fontSize = 10.sp, color = Color(0xFF94A3B8), fontFamily = FontFamily.Monospace)
                                        }
                                        Switch(
                                            checked = !mod.disabled,
                                            onCheckedChange = { wantEnabled ->
                                                onToggleMagiskModule(mod.id, !wantEnabled)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onDisableAllModules,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isFa) "غیرفعال کردن همه ماژول‌ها" else "Disable All Modules",
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = onFixSelinuxContexts,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isFa) "Fix SELinux Contexts" else "Fix SELinux Contexts",
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showLockscreenConfirm = true },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "حذف دیتابیس قفل صفحه (SHRP Lockscreen Rescue)" else "Lockscreen PIN/Pattern DB Rescue (SHRP)",
                                fontSize = 11.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenTerminalTab,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isFa) "باز کردن ترمینال (Termux)" else "Open Interactive Terminal", fontSize = 11.sp)
                        }
                    }
                }

                HybridModuleTab.POWER -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isFa) {
                                "منوی یکپارچه ریبوت و تغییر حالت (مناسب سیستم، Fastboot، FastbootD، ریکاوری، EDL):"
                            } else {
                                "Unified Recovery Power & Reboot Matrix:"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )
                        val rows = HybridPowerTarget.values().toList().chunked(2)
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { target ->
                                    val isDanger = target == HybridPowerTarget.POWER_OFF ||
                                        target == HybridPowerTarget.EDL ||
                                        target == HybridPowerTarget.MTK_PRELOADER
                                    OutlinedButton(
                                        onClick = {
                                            if (isDanger) {
                                                pendingPowerConfirm = target
                                            } else {
                                                onExecutePowerAction(target)
                                            }
                                        },
                                        enabled = !isBusy,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (isFa) target.labelFa else target.labelEn,
                                            fontSize = 11.sp,
                                            color = if (isDanger) Color(0xFFFCA5A5) else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
        }
    }

    if (showFactoryResetConfirm) {
        AlertDialog(
            onDismissRequest = { showFactoryResetConfirm = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(30.dp)) },
            title = { Text(if (isFa) "تایید فرمت کامل Data" else "Confirm Factory Reset (Format Data)", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    text = if (isFa) {
                        "تمام اطلاعات کاربر (Userdata / Metadata) روی گوشی دوم پاک خواهد شد. آیا مطمئن هستید؟"
                    } else {
                        "This erases all userdata & metadata on the target phone. Continue?"
                    },
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFactoryResetConfirm = false
                        onWipeDataFactoryReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text(if (isFa) "فرمت کن" else "Format Data")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showFactoryResetConfirm = false }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }

    if (showLockscreenConfirm) {
        AlertDialog(
            onDismissRequest = { showLockscreenConfirm = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(30.dp)) },
            title = { Text(if (isFa) "تایید ابزار نجات قفل صفحه" else "Confirm Lockscreen DB Rescue", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    text = if (isFa) {
                        "فایل‌های locksettings.db و gatekeeper روی دستگاه خودتان/مجاز ابتدا در /sdcard بکاپ گرفته و سپس حذف می‌شوند. فقط روی دستگاه مجاز خودتان استفاده کنید."
                    } else {
                        "Backs up and removes locksettings.db* & gatekeeper keys on authorized rooted/recovery devices. Use only on devices you own."
                    },
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLockscreenConfirm = false
                        onRescueLockscreenDb()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                ) {
                    Text(if (isFa) "اجرا" else "Proceed")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLockscreenConfirm = false }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }

    val pendingPwr = pendingPowerConfirm
    if (pendingPwr != null) {
        AlertDialog(
            onDismissRequest = { pendingPowerConfirm = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(28.dp)) },
            title = { Text(if (isFa) "تایید عملیات پاور" else "Confirm Power Action", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    text = if (isFa) "آیا دستور «${pendingPwr.labelFa}» اجرا شود؟" else "Execute '${pendingPwr.labelEn}'?",
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPowerConfirm = null
                        onExecutePowerAction(pendingPwr)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text(if (isFa) "بله، اجرا کن" else "Confirm")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingPowerConfirm = null }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }
}
