package com.otgflashtool.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.tools.FileHashVerifyResult
import com.otgflashtool.app.tools.KernelTuningSnapshot
import com.otgflashtool.app.tools.LinuxAndServiceEngine
import com.otgflashtool.app.tools.LinuxRootfsEntry
import com.otgflashtool.app.tools.NetworkAndModemReport
import com.otgflashtool.app.tools.PartitionLsblkRow
import com.otgflashtool.app.tools.ServiceIntakeReport
import com.otgflashtool.app.tools.StorageHealthReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LinuxServiceMiniTab(val labelFa: String, val labelEn: String) {
    LSBLK_HEALTH("پارتیشن و سلامت", "lsblk & Health"),
    KERNEL_TUNE("کرنل لینوکس", "Kernel Tune"),
    MODEM_NET("مودم و شبکه", "Modem & Net"),
    CHROOT_LINUX("محیط لینوکس", "Linux RootFS"),
    HASH_CHECK("بررسی هش", "MD5 / SHA-256"),
    INTAKE_REPORT("گزارش تعمیرگاه", "Intake Report")
}

private fun copyServiceText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

/**
 * Self-contained built-in servicing & Linux toolkit card.
 * Performance rules:
 * - Collapsed by default (`initiallyExpanded = false`) -> zero lag when opening parent tab.
 * - Single active mini-tab composed (`when (activeTab)`).
 * - Zero polling loops; all I/O runs on Dispatchers.IO on explicit user tap.
 * - Authorized servicing only: zero external paid-box download links, zero IMEI/FRP/bypass exploits.
 */
@Composable
fun LinuxAndServiceCard(
    isFa: Boolean,
    hasRoot: Boolean,
    hasShizuku: Boolean,
    initiallyExpanded: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }
    var activeTab by remember { mutableIntStateOf(0) }
    var isWorking by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("") }
    var confirmAction by remember { mutableStateOf<Pair<String, suspend () -> Unit>?>(null) }

    val useRoot = hasRoot
    val useShizuku = !hasRoot && hasShizuku

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 2.dp)
            ) {
                Icon(
                    Icons.Default.Terminal,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(21.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFa) {
                            "ابزارهای داخلی تعمیراتی و لینوکس (جایگزین امکانات باکس)"
                        } else {
                            "Built-In Service-Box & Linux Power Suite"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isFa) {
                            "lsblk و سلامت eMMC/UFS · تنظیم کرنل · شبکه و بیس‌بند · Chroot · MD5/SHA-256 · گزارش پذیرش"
                        } else {
                            "lsblk & eMMC/UFS Health · Kernel Tune · Modem/Net · Chroot · Hash Verifier · Intake Report"
                        },
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = Color(0xFF94A3B8)
                )
            }

            if (isExpanded) {
                HorizontalDivider(color = Color(0xFF1E293B))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LinuxServiceMiniTab.values().forEachIndexed { idx, tab ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(0xFF0284C7) else Color(0xFF1E293B))
                                .clickable { activeTab = idx }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isFa) tab.labelFa else tab.labelEn,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else Color(0xFFCBD5E1),
                                maxLines = 1
                            )
                        }
                    }
                }

                if (statusBanner.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = statusBanner,
                            fontSize = 10.sp,
                            color = Color(0xFFBAE6FD),
                            lineHeight = 14.sp
                        )
                    }
                }

                when (activeTab) {
                    0 -> LsblkAndHealthTab(
                        isFa = isFa,
                        hasRoot = hasRoot,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        isWorking = isWorking,
                        onSetWorking = { isWorking = it },
                        onStatus = { statusBanner = it },
                        onConfirm = { msg, fn -> confirmAction = msg to fn }
                    )
                    1 -> KernelTuneTab(
                        isFa = isFa,
                        hasRoot = hasRoot,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        isWorking = isWorking,
                        onSetWorking = { isWorking = it },
                        onStatus = { statusBanner = it },
                        onConfirm = { msg, fn -> confirmAction = msg to fn }
                    )
                    2 -> ModemAndNetworkTab(
                        isFa = isFa,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        isWorking = isWorking,
                        onSetWorking = { isWorking = it },
                        onStatus = { statusBanner = it }
                    )
                    3 -> LinuxChrootTab(
                        isFa = isFa,
                        hasRoot = hasRoot,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        isWorking = isWorking,
                        onSetWorking = { isWorking = it },
                        onStatus = { statusBanner = it },
                        onConfirm = { msg, fn -> confirmAction = msg to fn }
                    )
                    4 -> HashVerifierTab(
                        isFa = isFa,
                        isWorking = isWorking,
                        onSetWorking = { isWorking = it },
                        onStatus = { statusBanner = it }
                    )
                    5 -> IntakeReportTab(
                        isFa = isFa,
                        onStatus = { statusBanner = it }
                    )
                }
            }
        }
    }

    val pending = confirmAction
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            containerColor = Color(0xFF0F172A),
            title = {
                Text(
                    if (isFa) "تأیید اجرای عملیات" else "Confirm Operation",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(pending.first, color = Color(0xFFCBD5E1), fontSize = 12.sp, lineHeight = 18.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmAction = null
                        scope.launch {
                            isWorking = true
                            try {
                                pending.second()
                            } finally {
                                isWorking = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                ) {
                    Text(if (isFa) "بله، اجرا شود" else "Proceed", fontSize = 12.sp)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmAction = null }) {
                    Text(if (isFa) "انصراف" else "Cancel", fontSize = 12.sp)
                }
            }
        )
    }
}

@Composable
private fun LsblkAndHealthTab(
    isFa: Boolean,
    hasRoot: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    isWorking: Boolean,
    onSetWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit,
    onConfirm: (String, suspend () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<PartitionLsblkRow>>(emptyList()) }
    var health by remember { mutableStateOf<StorageHealthReport?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "نقشه پارتیشن‌های /dev/block/by-name (مشابه lsblk لینوکس)، خواندن نشانگرهای فرسایش حافظه eMMC/UFS و بکاپ تک‌فایله همراه با SHA256SUMS.txt."
            } else {
                "Linux lsblk-style /dev/block/by-name inspector, eMMC/UFS hardware wear check, and single-partition dd backup with SHA256SUMS.txt."
            },
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 16.sp
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                enabled = !isWorking && (useRoot || useShizuku),
                onClick = {
                    scope.launch {
                        onSetWorking(true)
                        try {
                            val list = withContext(Dispatchers.IO) {
                                LinuxAndServiceEngine.readLsblkPartitions(context, useRoot, useShizuku)
                            }
                            rows = list
                            onStatus(if (isFa) "${list.size} پارتیشن خوانده شد." else "Loaded ${list.size} partitions.")
                        } finally {
                            onSetWorking(false)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isFa) "اسکن lsblk" else "Scan lsblk", fontSize = 11.sp, maxLines = 1)
            }
            OutlinedButton(
                enabled = !isWorking && (useRoot || useShizuku),
                onClick = {
                    scope.launch {
                        onSetWorking(true)
                        try {
                            val h = withContext(Dispatchers.IO) {
                                LinuxAndServiceEngine.readStorageHealth(context, useRoot, useShizuku)
                            }
                            health = h
                            onStatus(if (isFa) h.summaryFa else h.summaryEn)
                        } finally {
                            onSetWorking(false)
                        }
                    }
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isFa) "سلامت حافظه" else "eMMC/UFS Health", fontSize = 11.sp, maxLines = 1)
            }
        }

        if (!useRoot && !useShizuku) {
            Text(
                text = if (isFa) "برای خواندن پارتیشن‌ها و سلامت حافظه، روت یا Shizuku لازم است." else "Root or Shizuku is required to read partitions and storage health.",
                fontSize = 10.sp,
                color = Color(0xFFFBBF24)
            )
        }

        health?.let { h ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (isFa) "حافظه: ${h.deviceName} · سازنده: ${h.manufacturerId}" else "Chip: ${h.deviceName} · Vendor: ${h.manufacturerId}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Life: ${h.lifeTimeRaw} · Pre-EOL: ${h.preEolInfo}",
                        fontSize = 10.sp,
                        color = Color(0xFF93C5FD),
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (isFa) h.summaryFa else h.summaryEn,
                        fontSize = 10.sp,
                        color = Color(0xFFCBD5E1)
                    )
                    if (h.recentIoErrors.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = h.recentIoErrors.take(5).joinToString("\n"),
                                fontSize = 9.sp,
                                color = Color(0xFFFCA5A5),
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }

        if (rows.isNotEmpty()) {
            val preview = rows.take(28)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                preview.forEach { row ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (row.isServiceCritical) Color(0xFF172554) else Color(0xFF0F172A),
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (row.isServiceCritical) Color(0xFF3B82F6).copy(alpha = 0.45f) else Color(0xFF1E293B),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${row.name}  (${row.sizeLabel})",
                                fontSize = 11.sp,
                                fontWeight = if (row.isServiceCritical) FontWeight.Bold else FontWeight.Medium,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${row.fsType} · ${row.mountPoint}",
                                fontSize = 9.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (row.isServiceCritical && hasRoot) {
                            IconButton(
                                enabled = !isWorking,
                                onClick = {
                                    val msg = if (isFa) {
                                        "آیا بکاپ امن از پارتیشن «${row.name}» همراه با فایل هش SHA256SUMS.txt در پوشه Download/OTGFlashTool_Backups ذخیره شود؟"
                                    } else {
                                        "Back up partition '${row.name}' with SHA256SUMS.txt to Download/OTGFlashTool_Backups?"
                                    }
                                    onConfirm(msg) {
                                        val (ok, out) = withContext(Dispatchers.IO) {
                                            LinuxAndServiceEngine.backupSinglePartition(context, true, row.name)
                                        }
                                        onStatus(if (ok) out else "Backup failed: $out")
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.Save,
                                    contentDescription = "Backup",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                if (rows.size > preview.size) {
                    Text(
                        text = if (isFa) "+ ${rows.size - preview.size} پارتیشن دیگر (موارد حساس در بالا مرتب شده‌اند)" else "+ ${rows.size - preview.size} more partitions (critical ones sorted first)",
                        fontSize = 10.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}

@Composable
private fun KernelTuneTab(
    isFa: Boolean,
    hasRoot: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    isWorking: Boolean,
    onSetWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit,
    onConfirm: (String, suspend () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var snap by remember { mutableStateOf<KernelTuningSnapshot?>(null) }
    var swapInput by remember { mutableStateOf("60") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "خواندن و تنظیم موقت (برگشت‌پذیر پس از ریبوت) پارامترهای کرنل لینوکس: CPU Governor، زمان‌بند I/O، ZRAM، vm.swappiness و پیش‌نمایش sysctl."
            } else {
                "Inspect and apply temporary (reboot-reversible) Linux kernel tunings: CPU Governor, I/O Scheduler, ZRAM, vm.swappiness & sysctl preview."
            },
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 16.sp
        )

        Button(
            enabled = !isWorking && (useRoot || useShizuku),
            onClick = {
                scope.launch {
                    onSetWorking(true)
                    try {
                        val res = withContext(Dispatchers.IO) {
                            LinuxAndServiceEngine.readKernelTuning(context, useRoot, useShizuku)
                        }
                        snap = res
                        res.swappiness.toIntOrNull()?.let { swapInput = it.toString() }
                        onStatus(if (isFa) "اطلاعات زنده کرنل بارگذاری شد." else "Kernel snapshot loaded.")
                    } finally {
                        onSetWorking(false)
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isFa) "خواندن وضعیت فعلی کرنل و sysctl" else "Read Kernel & sysctl Snapshot", fontSize = 11.sp)
        }

        snap?.let { s ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Governor: ${s.currentGovernor} · I/O: ${s.currentIoScheduler}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Swappiness: ${s.swappiness} · ZRAM: ${s.zramSizeMb} MB",
                        fontSize = 10.sp,
                        color = Color(0xFF93C5FD),
                        fontFamily = FontFamily.Monospace
                    )

                    if (hasRoot && s.availableGovernors.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isFa) "انتخاب سریع Governor (موقت تا ریبوت):" else "Quick Governor (temporary until reboot):",
                            fontSize = 10.sp,
                            color = Color(0xFFCBD5E1)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            s.availableGovernors.forEach { gov ->
                                OutlinedButton(
                                    enabled = !isWorking,
                                    onClick = {
                                        val msg = if (isFa) {
                                            "تغییر موقت CPU Governor به «$gov» اعمال شود؟ (با ری‌استارت گوشی به حالت پیش‌فرض برمی‌گردد)"
                                        } else {
                                            "Temporarily switch CPU Governor to '$gov'? (Reverts after reboot)"
                                        }
                                        onConfirm(msg) {
                                            val (ok, out) = withContext(Dispatchers.IO) {
                                                LinuxAndServiceEngine.applyKernelProfile(context, true, gov, null)
                                            }
                                            onStatus(if (ok) "Governor -> $gov" else out)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(gov, fontSize = 10.sp, maxLines = 1)
                                }
                            }
                        }
                    }

                    if (hasRoot) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = swapInput,
                                onValueChange = { swapInput = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("swappiness (10–160)", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = !isWorking,
                                onClick = {
                                    val valInt = swapInput.toIntOrNull()
                                    if (valInt == null || valInt !in 10..160) {
                                        onStatus(if (isFa) "مقدار باید بین ۱۰ تا ۱۶۰ باشد." else "Enter a value between 10 and 160.")
                                    } else {
                                        val msg = if (isFa) {
                                            "مقدار vm.swappiness به‌صورت موقت روی $valInt تنظیم شود؟"
                                        } else {
                                            "Temporarily set vm.swappiness=$valInt?"
                                        }
                                        onConfirm(msg) {
                                            val (ok, out) = withContext(Dispatchers.IO) {
                                                LinuxAndServiceEngine.applyKernelProfile(context, true, null, valInt)
                                            }
                                            onStatus(if (ok) "vm.swappiness=$valInt" else out)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text(if (isFa) "اعمال" else "Apply", fontSize = 11.sp)
                            }
                        }
                    }

                    if (s.sysctlPreview.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = s.sysctlPreview.joinToString("\n"),
                                fontSize = 9.sp,
                                color = Color(0xFFA7F3D0),
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModemAndNetworkTab(
    isFa: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    isWorking: Boolean,
    onSetWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pingHost by remember { mutableStateOf("1.1.1.1") }
    var report by remember { mutableStateOf<NetworkAndModemReport?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "عیب‌یابی کاملاً مجاز و فقط-خواندنی بیس‌بند/مودم/سیم‌کارت + ابزارهای شبکه لینوکس (ip addr, ss/netstat, ping). بدون دست‌کاری IMEI یا قفل شبکه."
            } else {
                "Read-only baseband/SIM/carrier diagnostics + Linux network tools (ip addr, ss/netstat, ping). Zero IMEI or lock modifications."
            },
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 16.sp
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = pingHost,
                onValueChange = { pingHost = it.take(64) },
                label = { Text(if (isFa) "میزبان Ping" else "Ping Host", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                enabled = !isWorking,
                onClick = {
                    scope.launch {
                        onSetWorking(true)
                        try {
                            val r = withContext(Dispatchers.IO) {
                                LinuxAndServiceEngine.readNetworkAndModemReport(context, useRoot, useShizuku, pingHost)
                            }
                            report = r
                            onStatus(if (isFa) "گزارش مودم و شبکه آماده شد." else "Network & modem report ready.")
                        } finally {
                            onSetWorking(false)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                modifier = Modifier.height(42.dp)
            ) {
                Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isFa) "بررسی" else "Check", fontSize = 11.sp)
            }
        }

        report?.let { r ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Baseband: ${r.basebandVersion}\nSIM: ${r.simState} · Operator: ${r.operatorName} · Carrier/CSC: ${r.carrierId}",
                        fontSize = 10.sp,
                        color = Color(0xFFE2E8F0),
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 15.sp
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        if (r.interfaces.isNotEmpty()) {
                            Text(
                                text = "── ip -br addr ──\n" + r.interfaces.joinToString("\n"),
                                fontSize = 9.sp,
                                color = Color(0xFF93C5FD),
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 13.sp
                            )
                        }
                        if (r.listeningSockets.isNotEmpty()) {
                            Text(
                                text = "── ss / netstat ──\n" + r.listeningSockets.joinToString("\n"),
                                fontSize = 9.sp,
                                color = Color(0xFFFDE68A),
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 13.sp
                            )
                        }
                        Text(
                            text = "── ping ──\n" + r.pingResult,
                            fontSize = 9.sp,
                            color = Color(0xFFA7F3D0),
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LinuxChrootTab(
    isFa: Boolean,
    hasRoot: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    isWorking: Boolean,
    onSetWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit,
    onConfirm: (String, suspend () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<LinuxRootfsEntry>>(emptyList()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "تشخیص خودکار محیط‌های لینوکس (Kali NetHunter، Alpine، Debian، Ubuntu) در /data/local و /data/adb/linux، نمایش تعداد mount فعال، کپی اسکریپت ورود و unmount ایمن."
            } else {
                "Scans Kali NetHunter, Alpine, Debian & Ubuntu rootfs folders, shows active bind mounts, copies enter script, and safely unmounts chroot."
            },
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 16.sp
        )

        Button(
            enabled = !isWorking && (useRoot || useShizuku),
            onClick = {
                scope.launch {
                    onSetWorking(true)
                    try {
                        val list = withContext(Dispatchers.IO) {
                            LinuxAndServiceEngine.scanLinuxRootfs(context, useRoot, useShizuku)
                        }
                        entries = list
                        onStatus(
                            if (list.isEmpty()) {
                                if (isFa) "هیچ rootfs لینوکسی در مسیرهای استاندارد پیدا نشد." else "No Linux rootfs found in standard paths."
                            } else {
                                if (isFa) "${list.size} محیط لینوکس شناسایی شد." else "Found ${list.size} Linux rootfs environments."
                            }
                        )
                    } finally {
                        onSetWorking(false)
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isFa) "اسکن محیط‌های Chroot / NetHunter" else "Scan Chroot / NetHunter RootFS", fontSize = 11.sp)
        }

        entries.forEach { e ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "${e.distroHint} · ${e.sizeHint} · mounts: ${e.activeMounts}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = e.path,
                        fontSize = 9.sp,
                        color = Color(0xFF93C5FD),
                        fontFamily = FontFamily.Monospace
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                copyServiceText(context, "Chroot Script", e.enterScript)
                                onStatus(if (isFa) "اسکریپت ورود Chroot کپی شد." else "Chroot enter script copied.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isFa) "کپی اسکریپت" else "Copy Enter Script", fontSize = 10.sp)
                        }
                        if (hasRoot && e.activeMounts > 0) {
                            OutlinedButton(
                                enabled = !isWorking,
                                onClick = {
                                    val msg = if (isFa) {
                                        "آیا مسیرهای dev/pts، dev، sys و proc از «${e.path}» به‌صورت ایمن unmount شوند؟"
                                    } else {
                                        "Safely lazy-unmount dev/pts, dev, sys & proc inside '${e.path}'?"
                                    }
                                    onConfirm(msg) {
                                        val (ok, out) = withContext(Dispatchers.IO) {
                                            LinuxAndServiceEngine.unmountLinuxRootfs(context, true, e.path)
                                        }
                                        onStatus(if (ok) out else "Unmount failed: $out")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(32.dp)
                            ) {
                                Text(if (isFa) "Unmount ایمن" else "Safe Unmount", fontSize = 10.sp, color = Color(0xFFFBBF24))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HashVerifierTab(
    isFa: Boolean,
    isWorking: Boolean,
    onSetWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expectedHash by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<FileHashVerifyResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                onSetWorking(true)
                try {
                    val res = withContext(Dispatchers.IO) {
                        LinuxAndServiceEngine.verifyFileHashes(context.contentResolver, uri, expectedHash)
                    }
                    res.onSuccess {
                        result = it
                        onStatus(if (isFa) "هش MD5 و SHA-256 محاسبه شد." else "MD5 & SHA-256 computed.")
                    }.onFailure { err ->
                        onStatus(err.message ?: "Hash calculation failed")
                    }
                } finally {
                    onSetWorking(false)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "بررسی سالم بودن فایل رام، کرنل یا ماژول با محاسبه جریانی MD5 و SHA-256 قبل از فلش (بدون پر شدن رم، کاملاً آفلاین)."
            } else {
                "Verify firmware, kernel, or module integrity via streaming MD5 & SHA-256 calculation before flashing (low RAM, fully offline)."
            },
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 16.sp
        )

        OutlinedTextField(
            value = expectedHash,
            onValueChange = { expectedHash = it.trim() },
            label = { Text(if (isFa) "هش مرجع MD5 یا SHA-256 (اختیاری)" else "Expected MD5 or SHA-256 (optional)", fontSize = 10.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = !isWorking,
            onClick = { picker.launch(arrayOf("*/*")) },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isFa) "انتخاب فایل و محاسبه MD5 / SHA-256" else "Pick File & Compute Hashes", fontSize = 11.sp)
        }

        result?.let { r ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        when (r.matchedExpected) {
                            true -> Color(0xFF10B981)
                            false -> Color(0xFFEF4444)
                            null -> Color(0xFF334155)
                        },
                        RoundedCornerShape(10.dp)
                    )
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (r.matchedExpected) {
                            true -> Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                            false -> Icon(Icons.Default.Warning, null, tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                            null -> Icon(Icons.Default.Security, null, tint = Color(0xFF60A5FA), modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = when (r.matchedExpected) {
                                true -> if (isFa) "هش کاملاً مطابقت دارد!" else "Hash MATCHED!"
                                false -> if (isFa) "هش مطابقت ندارد — فلش نکنید!" else "Hash MISMATCH — do NOT flash!"
                                null -> r.fileName
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "File: ${r.fileName} (${r.sizeBytes} bytes)\nMD5: ${r.md5}\nSHA-256: ${r.sha256}",
                            fontSize = 9.sp,
                            color = Color(0xFFCBD5E1),
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 14.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            copyServiceText(context, "SHA-256", r.sha256)
                            onStatus(if (isFa) "SHA-256 کپی شد." else "SHA-256 copied.")
                        },
                        modifier = Modifier.height(30.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isFa) "کپی SHA-256" else "Copy SHA-256", fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun IntakeReportTab(
    isFa: Boolean,
    onStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<ServiceIntakeReport?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "تهیه برگه مشخصات فنی پذیرش تعمیرگاه (سلامت و چرخه باتری، فرکانس زنده CPU، بوت‌لودر، اسلات A/B، بیس‌بند و کرنل)."
            } else {
                "Generate a read-only repair-shop intake sheet (battery health/cycles, live CPU frequencies, bootloader, A/B slot, baseband & kernel)."
            },
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 16.sp
        )

        Button(
            onClick = {
                scope.launch {
                    val r = withContext(Dispatchers.IO) {
                        LinuxAndServiceEngine.generateServiceIntakeReport(context)
                    }
                    report = r
                    onStatus(if (isFa) "گزارش پذیرش تولید شد." else "Intake report generated.")
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isFa) "تولید گزارش پذیرش تعمیرگاه" else "Generate Service Intake Report", fontSize = 11.sp)
        }

        report?.let { r ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = r.text,
                            fontSize = 9.sp,
                            color = Color(0xFFE2E8F0),
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 14.sp
                        )
                    }
                    Button(
                        onClick = {
                            copyServiceText(context, "Intake Report", r.text)
                            onStatus(if (isFa) "گزارش پذیرش کپی شد." else "Intake report copied.")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isFa) "کپی گزارش کامل" else "Copy Full Report", fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
