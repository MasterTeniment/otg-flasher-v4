package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.otgflashtool.app.usb.DriverCorePcPackage
import com.otgflashtool.app.usb.DriverCoreSnapshot
import com.otgflashtool.app.usb.DriverCoreState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriverCoreUpdaterCard(
    isFa: Boolean,
    snapshot: DriverCoreSnapshot,
    isBusy: Boolean,
    isChecking: Boolean,
    updatingCoreId: String?,
    downloadingPkgId: String?,
    downloadProgressFraction: Float,
    statusNote: String?,
    statusIsError: Boolean,
    lastCheckSource: String?,
    onCheckCoreUpdates: () -> Unit,
    onUpdateCore: (DriverCoreState) -> Unit,
    onUpdateAllOutdated: () -> Unit,
    onResetBuiltInCores: () -> Unit,
    onDownloadPcPackage: (DriverCorePcPackage) -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    val outdatedCount = remember(snapshot.cores) { snapshot.cores.count { it.hasUpdate } }
    var filterMode by remember { mutableStateOf(0) } // 0=All, 1=Updates Only, 2=PC Packages
    val dateStr = remember(snapshot.lastCheckedMs) {
        if (snapshot.lastCheckedMs <= 0L) {
            ""
        } else {
            runCatching {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(snapshot.lastCheckedMs))
            }.getOrDefault("")
        }
    }

    val filteredCores = remember(snapshot.cores, filterMode) {
        when (filterMode) {
            1 -> snapshot.cores.filter { it.hasUpdate }
            2 -> snapshot.cores.filter { it.pcPackages.isNotEmpty() }
            else -> snapshot.cores
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (outdatedCount > 0) Color(0xFF10B981).copy(alpha = 0.65f) else Color(0xFF2563EB).copy(alpha = 0.45f),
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
                        imageVector = if (outdatedCount > 0) Icons.Default.SystemUpdate else Icons.Default.Memory,
                        contentDescription = null,
                        tint = if (outdatedCount > 0) Color(0xFF34D399) else Color(0xFF38BDF8),
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = if (isFa) {
                                "آپدیت‌چکر و دانلودر هسته‌های درایور USB"
                            } else {
                                "USB Driver Core Updater & Downloader"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isFa) {
                                "${snapshot.cores.size} هسته فعال (Samsung · Google/ADB · Xiaomi · Qualcomm · MTK · Huawei · OEM · UART) · ${snapshot.activeRuleCount} شناسه VID:PID · نسخه پایه v${snapshot.installedManifestVersion}"
                            } else {
                                "${snapshot.cores.size} active cores (Samsung · Google/ADB · Xiaomi · Qualcomm · MTK · Huawei · OEM · UART) · ${snapshot.activeRuleCount} VID:PID rules · v${snapshot.installedManifestVersion}"
                            },
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }

            Text(
                text = if (isFa) {
                    "دریافت آنلاین آخرین شناسه‌های VID/PID و پروتکل‌های هسته OTG (بدون نیاز به نصب مجدد کل APK) به همراه دانلودر بسته‌های رسمی Google USB Driver و Platform-Tools برای کامپیوتر."
                } else {
                    "Fetch online VID/PID & protocol updates for built-in OTG driver cores (hot-applied without reinstalling the APK), plus official PC USB Driver / Platform-Tools ZIP downloads."
                },
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = Color(0xFFCBD5E1)
            )

            // Action Buttons Row: Check Updates + Update All Outdated
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCheckCoreUpdates,
                    enabled = !isBusy && !isChecking && updatingCoreId == null,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isChecking) {
                            if (isFa) "در حال بررسی..." else "Checking..."
                        } else {
                            if (isFa) "بررسی آپدیت هسته‌ها" else "Check Core Updates"
                        },
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (outdatedCount > 0) {
                    Button(
                        onClick = onUpdateAllOutdated,
                        enabled = !isBusy && !isChecking && updatingCoreId == null,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isFa) "آپدیت همه ($outdatedCount)" else "Update All ($outdatedCount)",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isChecking || updatingCoreId != null || downloadingPkgId != null) {
                LinearProgressIndicator(
                    progress = { if (downloadingPkgId != null && downloadProgressFraction > 0f) downloadProgressFraction else 0.5f },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF38BDF8),
                    trackColor = Color(0xFF1E293B)
                )
            }

            if (!statusNote.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = if (statusIsError) Color(0xFF7F1D1D).copy(alpha = 0.35f) else Color(0xFF064E3B).copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .border(
                            1.dp,
                            if (statusIsError) Color(0xFFEF4444).copy(alpha = 0.45f) else Color(0xFF10B981).copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = statusNote,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = if (statusIsError) Color(0xFFFCA5A5) else Color(0xFF6EE7B7)
                    )
                }
            }

            if (dateStr.isNotBlank()) {
                val srcSuffix = if (!lastCheckSource.isNullOrBlank()) " · $lastCheckSource" else ""
                Text(
                    text = if (isFa) "آخرین بررسی: $dateStr$srcSuffix" else "Last checked: $dateStr$srcSuffix",
                    fontSize = 10.sp,
                    color = Color(0xFF64748B)
                )
            }

            // Filter Pills
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0 to (if (isFa) "همه هسته‌ها (${snapshot.cores.size})" else "All Cores (${snapshot.cores.size})"),
                    1 to (if (isFa) "آپدیت موجود ($outdatedCount)" else "Updates ($outdatedCount)"),
                    2 to (if (isFa) "بسته‌های PC / ADB" else "PC / ADB Packages")
                ).forEach { (idx, title) ->
                    val sel = filterMode == idx
                    if (sel) {
                        Button(
                            onClick = { filterMode = idx },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(title, fontSize = 11.sp, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { filterMode = idx },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(title, fontSize = 11.sp, maxLines = 1, color = Color(0xFFCBD5E1))
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF1E293B))

            if (filteredCores.isEmpty()) {
                Text(
                    text = if (isFa && filterMode == 1) {
                        "همه هسته‌های درایور هم‌اکنون به‌روز هستند ✅"
                    } else if (filterMode == 1) {
                        "All USB driver cores are already up to date ✅"
                    } else {
                        if (isFa) "موردی یافت نشد." else "No cores matched."
                    },
                    fontSize = 12.sp,
                    color = Color(0xFF34D399)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredCores.forEach { core ->
                        val thisUpdating = updatingCoreId == core.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0B1220), RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    if (core.hasUpdate) Color(0xFF10B981).copy(alpha = 0.65f) else Color(0xFF1E293B),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = core.categoryBadge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (core.hasUpdate) Color(0xFF34D399) else Color(0xFF38BDF8),
                                    modifier = Modifier
                                        .background(Color(0xFF172554), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (!core.hasUpdate && core.remoteVersion != null) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = if (core.hasUpdate && core.remoteVersion != null) {
                                            "v${core.installedVersion} → v${core.remoteVersion}"
                                        } else {
                                            "v${core.installedVersion} · ${core.entries.size} PID"
                                        },
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (core.hasUpdate) Color(0xFF34D399) else Color(0xFF94A3B8)
                                    )
                                }
                            }

                            Text(
                                text = if (isFa) core.nameFa else core.nameEn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )

                            val notes = if (isFa) core.changelogFa else core.changelogEn
                            if (notes.isNotBlank()) {
                                Text(
                                    text = notes,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            if (core.vids.isNotEmpty()) {
                                Text(
                                    text = "VID: ${core.vids.joinToString(", ")}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF60A5FA)
                                )
                            }

                            if (core.hasUpdate) {
                                Button(
                                    onClick = { onUpdateCore(core) },
                                    enabled = !isBusy && !isChecking && updatingCoreId == null,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (thisUpdating) {
                                            if (isFa) "در حال دانلود و اعمال..." else "Updating..."
                                        } else {
                                            if (isFa) "دانلود و آپدیت هسته (v${core.remoteVersion})" else "Download & Update Core (v${core.remoteVersion})"
                                        },
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            } else if (core.remoteVersion != null) {
                                OutlinedButton(
                                    onClick = { onUpdateCore(core) },
                                    enabled = !isBusy && !isChecking && updatingCoreId == null,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (thisUpdating) {
                                            if (isFa) "در حال همگام‌سازی..." else "Syncing..."
                                        } else {
                                            if (isFa) "همگام‌سازی مجدد قوانین هسته" else "Re-sync Core Rules"
                                        },
                                        fontSize = 11.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }

                            core.pcPackages.forEach { pkg ->
                                val pkgDownloading = downloadingPkgId == pkg.id
                                if (pkg.isDirectDownload) {
                                    Button(
                                        onClick = { onDownloadPcPackage(pkg) },
                                        enabled = !isBusy && downloadingPkgId == null,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E40AF)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (pkgDownloading) {
                                                if (isFa) "در حال دانلود ${pkg.fileName}..." else "Downloading ${pkg.fileName}..."
                                            } else {
                                                if (isFa) pkg.titleFa else pkg.titleEn
                                            },
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onOpenExternalUrl(pkg.url) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF60A5FA))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isFa) pkg.titleFa else pkg.titleEn,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (snapshot.cores.any { it.isOtaUpdated }) {
                OutlinedButton(
                    onClick = onResetBuiltInCores,
                    enabled = !isBusy && !isChecking && updatingCoreId == null,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFFFBBF24))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFa) "بازنشانی هسته‌ها به نسخه پیش‌فرض برنامه" else "Reset Cores to Built-In Defaults",
                        fontSize = 11.sp,
                        color = Color(0xFFFBBF24)
                    )
                }
            }
        }
    }
}
