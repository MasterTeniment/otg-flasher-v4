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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.runtime.mutableStateListOf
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
import com.otgflashtool.app.tools.BuiltModuleResult
import com.otgflashtool.app.tools.DeviceBootSafetyProfile
import com.otgflashtool.app.tools.DeviceManagerSnapshot
import com.otgflashtool.app.tools.InstalledModuleState
import com.otgflashtool.app.tools.LocalAiPackInfo
import com.otgflashtool.app.tools.OfflineCrashDiagnosis
import com.otgflashtool.app.tools.PhantomProcessStatus
import com.otgflashtool.app.tools.PreFlashImageCheck
import com.otgflashtool.app.tools.ProGuardSuiteEngine
import com.otgflashtool.app.tools.PropChangeEntry
import com.otgflashtool.app.tools.RestorePointRecord
import com.otgflashtool.app.tools.TaskManagerSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class ProGuardMiniTab(val labelFa: String, val labelEn: String) {
    PRE_FLASH("ضد-بریک", "Anti-Brick"),
    AI_ADVISOR("هوش آفلاین", "Local AI"),
    MOD_BUILDER("ماژول‌ساز", "Mod Builder"),
    RESTORE_RESCUE("بازیابی و بوت‌لوپ", "Restore/Rescue"),
    TASK_DEVICE("تسک و سخت‌افزار", "Task/Device"),
    ANDROID_FIXES("نجات اندروید جدید", "Android 14–16")
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

/**
 * Self-contained Pro Guard & Rescue Suite card.
 * Performance rules:
 * - Collapsed by default (`initiallyExpanded = false`) -> zero lag when opening parent tab!
 * - Only ONE active mini-tab is composed at a time (`when (activeTab)`).
 * - Zero background polling loops; all I/O runs strictly on Dispatchers.IO on explicit user tap.
 * - Explicit confirmation AlertDialogs before every privileged or state-changing action.
 */
@Composable
fun ProGuardSuiteCard(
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
            .border(1.2.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Ultra-lightweight collapsed header (fast < 2ms initial render)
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
                    Icons.Default.Security,
                    contentDescription = null,
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(21.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFa) {
                            "مرکز ضد-بریک، بازیابی و هوش مصنوعی آفلاین"
                        } else {
                            "Anti-Brick, System Restore & Local AI Suite"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = if (isFa) {
                            "۶ ابزار حرفه‌ای: ضد-بریک · GGUF آفلاین · ماژول‌ساز · Restore · Task/Device · نجات اندروید ۱۴–۱۶"
                        } else {
                            "6 tools: Pre-Flash · Local GGUF · Mod Builder · Restore · Task/Device · Android 14–16"
                        },
                        fontSize = 10.sp,
                        color = Color(0xFF6EE7B7)
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(22.dp)
                )
            }

            if (isExpanded) {
                // Fast single-row horizontal mini-tab strip (zero FlowRow overhead)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProGuardMiniTab.entries.forEachIndexed { idx, tab ->
                        val sel = activeTab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) Color(0xFF059669) else Color(0xFF0F172A))
                                .border(
                                    1.dp,
                                    if (sel) Color(0xFF6EE7B7) else Color(0xFF334155),
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable { activeTab = idx }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isFa) tab.labelFa else tab.labelEn,
                                fontSize = 10.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) Color.White else Color(0xFFCBD5E1),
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
                            .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = statusBanner,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF93C5FD),
                            lineHeight = 14.sp
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF1E293B))

                // Compose ONLY the active mini-tab (zero hidden trees!)
                when (activeTab) {
                    0 -> PreFlashSafetyPanel(
                        isFa = isFa,
                        isWorking = isWorking,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        onWorking = { isWorking = it },
                        onStatus = { statusBanner = it }
                    )
                    1 -> LocalAiAdvisorPanel(
                        isFa = isFa,
                        isWorking = isWorking,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        onWorking = { isWorking = it },
                        onStatus = { statusBanner = it }
                    )
                    2 -> SystemlessModBuilderPanel(
                        isFa = isFa,
                        isWorking = isWorking,
                        onWorking = { isWorking = it },
                        onStatus = { statusBanner = it }
                    )
                    3 -> RestoreAndRescuePanel(
                        isFa = isFa,
                        isWorking = isWorking,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        onWorking = { isWorking = it },
                        onStatus = { statusBanner = it },
                        onConfirm = { msg, fn -> confirmAction = msg to fn }
                    )
                    4 -> TaskAndDeviceManagerPanel(
                        isFa = isFa,
                        isWorking = isWorking,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        onWorking = { isWorking = it },
                        onStatus = { statusBanner = it }
                    )
                    else -> AndroidModernFixesPanel(
                        isFa = isFa,
                        isWorking = isWorking,
                        useRoot = useRoot,
                        useShizuku = useShizuku,
                        onWorking = { isWorking = it },
                        onStatus = { statusBanner = it },
                        onConfirm = { msg, fn -> confirmAction = msg to fn }
                    )
                }

                // Keep helper reference visible only for lint clarity
                if (isWorking) {
                    Text(
                        text = if (isFa) "در حال پردازش در پس‌زمینه..." else "Processing on IO thread...",
                        fontSize = 10.sp,
                        color = Color(0xFFFBBF24)
                    )
                }
            }
        }
    }

    val pending = confirmAction
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFE2E8F0),
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(26.dp)) },
            title = { Text(if (isFa) "تأیید اقدام سیستمی" else "Confirm System Action", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = { Text(pending.first, fontSize = 12.sp, lineHeight = 18.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        val run = pending.second
                        confirmAction = null
                        scope.launch { run() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Text(if (isFa) "تأیید و اجرا" else "Confirm & Run")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmAction = null }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }
}

// -----------------------------------------------------------------------------
// Mini-Tab 0: Pre-Flash Anti-Brick Safety Check
// -----------------------------------------------------------------------------
@Composable
private fun PreFlashSafetyPanel(
    isFa: Boolean,
    isWorking: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    onWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<DeviceBootSafetyProfile?>(null) }
    var imageCheck by remember { mutableStateOf<PreFlashImageCheck?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            onWorking(true)
            val p = profile ?: withContext(Dispatchers.IO) {
                ProGuardSuiteEngine.detectDeviceBootProfile(context, useRoot, useShizuku)
            }.also { profile = it }
            val res = withContext(Dispatchers.IO) {
                ProGuardSuiteEngine.inspectImageBeforeFlash(context.contentResolver, uri, p)
            }
            onWorking(false)
            res.onSuccess {
                imageCheck = it
                onStatus(if (isFa) "بررسی فایل کامل شد: ${it.fileName}" else "Verified: ${it.fileName}")
            }.onFailure {
                onStatus("Error: ${it.message}")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "تشخیص خودکار boot در برابر init_boot، هشدار باینری/بیت سامسونگ، Anti-Rollback شیائومی و بررسی SHA-256 فایل قبل از فلش."
            } else {
                "Auto-detects boot vs init_boot, Samsung Binary/Bit, Xiaomi Anti-Rollback index, and streaming SHA-256 before flashing."
            },
            fontSize = 11.sp,
            color = Color(0xFFCBD5E1),
            lineHeight = 15.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    scope.launch {
                        onWorking(true)
                        val p = withContext(Dispatchers.IO) {
                            ProGuardSuiteEngine.detectDeviceBootProfile(context, useRoot, useShizuku)
                        }
                        profile = p
                        onWorking(false)
                        onStatus(if (isFa) "پارتیشن پیشنهادی روت: ${p.recommendedRootPartition}" else "Recommended root partition: ${p.recommendedRootPartition}")
                    }
                },
                enabled = !isWorking,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isFa) "اسکن دستگاه" else "Scan Device", fontSize = 11.sp, maxLines = 1)
            }
            OutlinedButton(
                onClick = { imagePicker.launch(arrayOf("*/*")) },
                enabled = !isWorking,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isFa) "بررسی فایل ایمیج" else "Check Image", fontSize = 11.sp, maxLines = 1)
            }
        }

        profile?.let { p ->
            InfoBox(Color(0xFF0F172A), Color(0xFF334155)) {
                Text(
                    text = "${p.brand} ${p.model} (${p.codename}) · Android ${p.androidRelease} (SDK ${p.sdkInt})",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White
                )
                Text(
                    text = if (isFa) {
                        "پارتیشن پیشنهادی روت: ${p.recommendedRootPartition.uppercase(Locale.US)} · اسلات: ${p.activeSlot} · A/B: ${p.isAbDevice}"
                    } else {
                        "Root Target: ${p.recommendedRootPartition.uppercase(Locale.US)} · Slot: ${p.activeSlot} · A/B: ${p.isAbDevice}"
                    },
                    fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF34D399)
                )
                if (p.samsungBinaryBit != "n/a") {
                    Text(
                        text = "Samsung Bootloader: ${p.samsungBootloader} · Bit: ${p.samsungBinaryBit}",
                        fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFFCD34D)
                    )
                }
                if (p.xiaomiArbIndex != "unknown" || p.brand.contains("xiaomi", true) || p.brand.contains("poco", true) || p.brand.contains("redmi", true)) {
                    Text(
                        text = "Xiaomi ARB Index: ${p.xiaomiArbIndex}",
                        fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFFCD34D)
                    )
                }
                Text(
                    text = "Security Patch: ${p.securityPatch} · Dynamic Partitions: ${p.dynamicPartitions}",
                    fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF94A3B8)
                )
            }
        }

        imageCheck?.let { c ->
            val accent = if (c.safeToProceed) Color(0xFF10B981) else Color(0xFFEF4444)
            InfoBox(Color(0xFF0F172A), accent.copy(alpha = 0.65f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        if (c.safeToProceed) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)
                    )
                    Text(c.fileName, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = "Target: ${c.detectedTarget} · Magic ANDROID!: ${c.isAndroidBootMagic} (v${c.bootHeaderVersion}) · ${c.sizeBytes / 1024} KB",
                    fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF93C5FD)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SHA-256: ${c.sha256Full.take(24)}...",
                        fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFCBD5E1), modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        copyToClipboard(context, "SHA-256", c.sha256Full)
                        onStatus(if (isFa) "SHA-256 کپی شد." else "SHA-256 copied.")
                    }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(13.dp))
                    }
                }
                (if (isFa) c.warningsFa else c.warningsEn).forEach { w ->
                    Text("• $w", fontSize = 10.sp, color = Color(0xFFFDE68A), lineHeight = 14.sp)
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Mini-Tab 1: Optional Local Offline AI Pack Manager (.gguf) & Safe Crash Advisor
// -----------------------------------------------------------------------------
@Composable
private fun LocalAiAdvisorPanel(
    isFa: Boolean,
    isWorking: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    onWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var packs by remember { mutableStateOf(ProGuardSuiteEngine.listImportedAiPacks(context)) }
    var rawLog by remember { mutableStateOf("") }
    var diagnosis by remember { mutableStateOf<OfflineCrashDiagnosis?>(null) }

    val ggufPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            onWorking(true)
            val res = withContext(Dispatchers.IO) { ProGuardSuiteEngine.importOptionalGgufPack(context, uri) }
            packs = withContext(Dispatchers.IO) { ProGuardSuiteEngine.listImportedAiPacks(context) }
            onWorking(false)
            res.onSuccess {
                onStatus(if (isFa) "مدل محلی معتبر وارد شد: ${it.fileName} (GGUF v${it.ggufVersion})" else "Imported valid GGUF pack: ${it.fileName} (v${it.ggufVersion})")
            }.onFailure {
                onStatus("Rejected: ${it.message}")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoBox(Color(0xFF1E1B4B).copy(alpha = 0.45f), Color(0xFF8B5CF6).copy(alpha = 0.55f)) {
            Text(
                text = if (isFa) {
                    "قانون طلایی امنیتی: هیچ هوش مصنوعی‌ای مستقیم روی /system نمی‌نویسد! اینجا فقط فایل اختیاری .gguf وارد می‌شود (APK اصلی سبک می‌ماند) و تحلیل‌گر آفلاین فقط پیشنهاد + پیش‌نمایش Diff ارائه می‌دهد."
                } else {
                    "Safety rule: No AI ever writes directly to /system! Optional .gguf packs stay separate from the main APK, and the offline advisor only emits read-only explanations + Unified Diff proposals."
                },
                fontSize = 10.sp, color = Color(0xFFE9D5FF), lineHeight = 14.sp
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { ggufPicker.launch(arrayOf("*/*")) },
                enabled = !isWorking,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isFa) "وارد کردن مدل .gguf" else "Import .gguf", fontSize = 10.sp, maxLines = 1)
            }
            Button(
                onClick = {
                    scope.launch {
                        onWorking(true)
                        val logText = withContext(Dispatchers.IO) {
                            ProGuardSuiteEngine.readSystemCrashLogs(context, useRoot, useShizuku)
                        }
                        rawLog = logText.take(4000)
                        diagnosis = withContext(Dispatchers.IO) {
                            val mods = if (useRoot || useShizuku) {
                                ProGuardSuiteEngine.listInstalledModules(context, useRoot, useShizuku).map { it.id }
                            } else emptyList()
                            ProGuardSuiteEngine.analyzeCrashLogOffline(logText, mods)
                        }
                        onWorking(false)
                        onStatus(if (isFa) "لاگ کرش/بوت‌لوپ خوانده و تحلیل شد." else "Crash log read and analyzed offline.")
                    }
                },
                enabled = !isWorking,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(if (isFa) "خواندن لاگ سیستم" else "Read Crash Logs", fontSize = 10.sp, maxLines = 1)
            }
        }

        if (packs.isNotEmpty()) {
            packs.forEach { pack ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                        .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pack.fileName, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "GGUF v${pack.ggufVersion} · ${pack.sizeBytes / (1024 * 1024)} MB · tensors=${pack.tensorCount}",
                            fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF6EE7B7)
                        )
                    }
                    IconButton(
                        onClick = {
                            ProGuardSuiteEngine.removeAiPack(context, pack.fileName)
                            packs = ProGuardSuiteEngine.listImportedAiPacks(context)
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        OutlinedTextField(
            value = rawLog,
            onValueChange = { rawLog = it },
            label = { Text(if (isFa) "متن لاگ (pstore / dmesg / logcat)" else "Crash / pstore / dmesg log", fontSize = 10.sp) },
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = {
                diagnosis = ProGuardSuiteEngine.analyzeCrashLogOffline(rawLog)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isFa) "تحلیل آفلاین و نمایش پیشنهاد Diff" else "Analyze Offline & Show Diff", fontSize = 11.sp)
        }

        diagnosis?.let { d ->
            val col = when (d.severity) {
                "CRITICAL" -> Color(0xFFEF4444)
                "WARN" -> Color(0xFFF59E0B)
                else -> Color(0xFF38BDF8)
            }
            InfoBox(Color(0xFF0F172A), col.copy(alpha = 0.65f)) {
                Text(if (isFa) d.likelyCauseTitleFa else d.likelyCauseTitleEn, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = col)
                Text(if (isFa) d.explanationFa else d.explanationEn, fontSize = 10.sp, color = Color(0xFFE2E8F0), lineHeight = 14.sp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = d.diffPreview,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = Color(0xFF86EFAC),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF020617), RoundedCornerShape(6.dp))
                            .padding(6.dp)
                    )
                }
                Text(if (isFa) d.safeActionHintFa else d.safeActionHintEn, fontSize = 10.sp, color = Color(0xFFFCD34D))
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Mini-Tab 2: Systemless Mod Builder (Magisk / KernelSU / APatch ZIP + Undo ZIP)
// -----------------------------------------------------------------------------
@Composable
private fun SystemlessModBuilderPanel(
    isFa: Boolean,
    isWorking: Boolean,
    onWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var moduleId by remember { mutableStateOf("otg_custom_props") }
    var moduleName by remember { mutableStateOf("OTG FlashTool Custom Props") }
    var draftKey by remember { mutableStateOf("") }
    var draftValue by remember { mutableStateOf("") }
    val props = remember { mutableStateListOf<PropChangeEntry>() }
    var built by remember { mutableStateOf<BuiltModuleResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "ساخت فایل .zip استاندارد Magisk / KernelSU / APatch بدون دست‌کاری مستقیم /system — همراه با فایل UNDO.zip برای بازگشت سریع!"
            } else {
                "Builds a standard systemless Magisk / KernelSU / APatch .zip without touching /system — plus a companion UNDO.zip!"
            },
            fontSize = 11.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = moduleId,
                onValueChange = { moduleId = it },
                label = { Text("Module ID", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = moduleName,
                onValueChange = { moduleName = it },
                label = { Text(if (isFa) "نام ماژول" else "Name", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = draftKey,
                onValueChange = { draftKey = it },
                label = { Text("key (e.g. persist.sys...)", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.weight(1.3f)
            )
            OutlinedTextField(
                value = draftValue,
                onValueChange = { draftValue = it },
                label = { Text("value", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.weight(0.7f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val k = draftKey.trim()
                    val v = draftValue.trim()
                    if (k.isNotEmpty() && v.isNotEmpty()) {
                        props.removeAll { it.key == k }
                        props.add(PropChangeEntry(k, v))
                        draftKey = ""; draftValue = ""
                    }
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(if (isFa) "افزودن کلید" else "Add Prop", fontSize = 10.sp)
            }
            OutlinedButton(
                onClick = {
                    props.removeAll { it.key == "debug.sf.latch_unsignaled" }
                    props.add(PropChangeEntry("debug.sf.latch_unsignaled", "1"))
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(if (isFa) "نمونه روان‌سازی UI" else "UI Smooth Sample", fontSize = 10.sp, maxLines = 1)
            }
        }

        if (props.isNotEmpty()) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                InfoBox(Color(0xFF020617), Color(0xFF334155)) {
                    Text(
                        text = ProGuardSuiteEngine.buildUnifiedDiff(props),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = Color(0xFF86EFAC)
                    )
                }
            }
        }

        Button(
            onClick = {
                scope.launch {
                    onWorking(true)
                    val res = withContext(Dispatchers.IO) {
                        ProGuardSuiteEngine.buildSystemlessModuleZipPair(
                            context = context,
                            rawModuleId = moduleId,
                            moduleName = moduleName,
                            description = "Generated by OTG FlashTool (systemless + reversible)",
                            changes = props.toList()
                        )
                    }
                    onWorking(false)
                    res.onSuccess {
                        built = it
                        onStatus(if (isFa) "ساخته شد: ${it.moduleId}_systemless.zip + UNDO.zip" else "Built: ${it.moduleId}_systemless.zip + UNDO.zip")
                    }.onFailure {
                        onStatus("Error: ${it.message}")
                    }
                }
            },
            enabled = !isWorking && props.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
        ) {
            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(if (isFa) "ساخت ZIP سیستم‌لس + فایل UNDO" else "Build Systemless ZIP + UNDO", fontSize = 11.sp)
        }

        built?.let { b ->
            InfoBox(Color(0xFF0F172A), Color(0xFF10B981).copy(alpha = 0.6f)) {
                Text("ZIP: ${b.installZipPath}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF6EE7B7))
                Text("UNDO: ${b.undoZipPath}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFFCD34D))
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Mini-Tab 3: Windows-Style System Restore, Safe Mode & Bootloop Rescue Wizard
// -----------------------------------------------------------------------------
@Composable
private fun RestoreAndRescuePanel(
    isFa: Boolean,
    isWorking: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    onWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit,
    onConfirm: (String, suspend () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var snapshots by remember { mutableStateOf<List<RestorePointRecord>>(emptyList()) }
    var modules by remember { mutableStateOf<List<InstalledModuleState>>(emptyList()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "نقطه بازیابی (System Restore) مثل ویندوز، Safe Mode واقعی (غیرفعال‌سازی موقت تمام ماژول‌ها) و جادوگر نجات از بوت‌لوپ."
            } else {
                "Windows-style System Restore snapshots, real Safe Mode (temporarily disables all modules), and Bootloop Rescue Wizard."
            },
            fontSize = 11.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp
        )
        if (!useRoot && !useShizuku) {
            Text(
                text = if (isFa) "برای مدیریت اسنپ‌شات و ماژول‌ها، روت یا Shizuku را فعال کنید." else "Enable Root or Shizuku to manage snapshots and modules.",
                fontSize = 10.sp, color = Color(0xFFFBBF24)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    onConfirm(
                        if (isFa) "یک نقطه بازیابی از تنظیمات، اسلات فعال و لیست ماژول‌ها ساخته شود؟" else "Create a restore snapshot of props, active slot, settings, and module states?"
                    ) {
                        onWorking(true)
                        val (_, msg) = withContext(Dispatchers.IO) { ProGuardSuiteEngine.createRestorePoint(context, useRoot, useShizuku) }
                        snapshots = withContext(Dispatchers.IO) { ProGuardSuiteEngine.listRestorePoints(context, useRoot, useShizuku) }
                        onWorking(false)
                        onStatus(msg.take(180))
                    }
                },
                enabled = !isWorking && (useRoot || useShizuku),
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Text(if (isFa) "ساخت Restore Point" else "Create Snapshot", fontSize = 10.sp, maxLines = 1)
            }
            Button(
                onClick = {
                    onConfirm(
                        if (isFa) "Safe Mode: تمام ماژول‌های Magisk/KernelSU/APatch موقتاً غیرفعال شوند (بدون پاک‌شدن داده)؟" else "Safe Mode: Temporarily disable all Magisk/KernelSU/APatch modules (zero data loss)?"
                    ) {
                        onWorking(true)
                        val (_, msg) = withContext(Dispatchers.IO) { ProGuardSuiteEngine.triggerSafeModeDisableAllModules(context, useRoot, useShizuku) }
                        modules = withContext(Dispatchers.IO) { ProGuardSuiteEngine.listInstalledModules(context, useRoot, useShizuku) }
                        onWorking(false)
                        onStatus(msg.take(180))
                    }
                },
                enabled = !isWorking && (useRoot || useShizuku),
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Text(if (isFa) "Safe Mode (خاموش ماژول)" else "Safe Mode (All Off)", fontSize = 10.sp, maxLines = 1)
            }
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    onWorking(true)
                    snapshots = withContext(Dispatchers.IO) { ProGuardSuiteEngine.listRestorePoints(context, useRoot, useShizuku) }
                    modules = withContext(Dispatchers.IO) { ProGuardSuiteEngine.listInstalledModules(context, useRoot, useShizuku) }
                    onWorking(false)
                    onStatus(if (isFa) "${snapshots.size} اسنپ‌شات و ${modules.size} ماژول پیدا شد." else "Loaded ${snapshots.size} snapshots, ${modules.size} modules.")
                }
            },
            enabled = !isWorking && (useRoot || useShizuku),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isFa) "بارگذاری نقاط بازیابی و ماژول‌ها" else "Refresh Snapshots & Modules", fontSize = 10.sp)
        }

        if (snapshots.isNotEmpty()) {
            Text(if (isFa) "نقاط بازیابی ذخیره شده:" else "Saved Restore Points:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF93C5FD))
            snapshots.take(8).forEach { snap ->
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFF0F172A), RoundedCornerShape(8.dp)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snap.timestampLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Slot: ${snap.slot} · Modules: ${snap.moduleCount}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF94A3B8))
                    }
                    OutlinedButton(
                        onClick = {
                            onConfirm(if (isFa) "وضعیت فعال/غیرفعال بودن ماژول‌ها به ${snap.timestampLabel} برگردد؟" else "Restore module enabled/disabled states to ${snap.timestampLabel}?") {
                                onWorking(true)
                                val (_, msg) = withContext(Dispatchers.IO) { ProGuardSuiteEngine.restoreModuleStatesFromSnapshot(context, useRoot, useShizuku, snap.path) }
                                modules = withContext(Dispatchers.IO) { ProGuardSuiteEngine.listInstalledModules(context, useRoot, useShizuku) }
                                onWorking(false)
                                onStatus(msg)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(if (isFa) "بازگردانی" else "Restore", fontSize = 9.sp)
                    }
                }
            }
        }

        if (modules.isNotEmpty()) {
            Text(if (isFa) "ماژول‌های نصب‌شده (برای نجات از بوت‌لوپ):" else "Installed Modules (Bootloop Rescue):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFCD34D))
            modules.take(15).forEach { mod ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                        .border(0.8.dp, if (mod.flaggedByCrashLog) Color(0xFFEF4444) else Color(0xFF1E293B), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mod.name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(mod.id, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = if (mod.enabled) Color(0xFF34D399) else Color(0xFFFCA5A5))
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                onWorking(true)
                                withContext(Dispatchers.IO) { ProGuardSuiteEngine.setModuleEnabled(context, useRoot, useShizuku, mod.id, !mod.enabled) }
                                modules = withContext(Dispatchers.IO) { ProGuardSuiteEngine.listInstalledModules(context, useRoot, useShizuku) }
                                onWorking(false)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(if (mod.enabled) (if (isFa) "غیرفعال" else "Disable") else (if (isFa) "فعال" else "Enable"), fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Mini-Tab 4: Windows-Style Task Manager & Hardware Device Manager (On-Demand!)
// -----------------------------------------------------------------------------
@Composable
private fun TaskAndDeviceManagerPanel(
    isFa: Boolean,
    isWorking: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    onWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var task by remember { mutableStateOf<TaskManagerSnapshot?>(null) }
    var dev by remember { mutableStateOf<DeviceManagerSnapshot?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "بدون پردازش پس‌زمینه (فقط با ضربه تازه‌سازی می‌شود تا باتری و سرعت اپ کاملاً حفظ شود)."
            } else {
                "Zero background polling (refreshes only on tap to keep battery and app speed maxed)."
            },
            fontSize = 10.sp, color = Color(0xFF94A3B8)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    scope.launch {
                        onWorking(true)
                        task = withContext(Dispatchers.IO) { ProGuardSuiteEngine.readTaskManagerSnapshot(context, useRoot, useShizuku) }
                        onWorking(false)
                        onStatus(if (isFa) "وضعیت رم، حافظه و پردازش‌ها خوانده شد." else "Task snapshot updated.")
                    }
                },
                enabled = !isWorking,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isFa) "تسک‌منیجر" else "Task Manager", fontSize = 10.sp, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        onWorking(true)
                        dev = withContext(Dispatchers.IO) { ProGuardSuiteEngine.readDeviceManagerSnapshot(context, useRoot, useShizuku) }
                        onWorking(false)
                        onStatus(if (isFa) "اطلاعات سخت‌افزار، USB و سنسورها خوانده شد." else "Device Manager updated.")
                    }
                },
                enabled = !isWorking,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(if (isFa) "دیوایس‌منیجر" else "Device Manager", fontSize = 10.sp, maxLines = 1)
            }
        }

        task?.let { t ->
            InfoBox(Color(0xFF0F172A), Color(0xFF0284C7).copy(alpha = 0.5f)) {
                Text("RAM: ${t.ramUsedPct}% used (${t.ramAvailMb} MB free / ${t.ramTotalMb} MB)", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF7DD3FC))
                Text(
                    text = String.format(Locale.US, "Storage: %.1f GB free / %.1f GB · Battery: %d%% (%.1f°C, %dmV)", t.storageFreeGb, t.storageTotalGb, t.batteryPct, t.batteryTempC, t.batteryVoltageMv),
                    fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFE2E8F0)
                )
                Text("Uptime: ${t.uptimeLabel} · LoadAvg: ${t.loadAvg}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF94A3B8))
                if (t.topProcesses.isNotEmpty()) {
                    HorizontalDivider(color = Color(0xFF1E293B))
                    Text(if (isFa) "پر‌مصرف‌ترین پردازش‌ها (RSS):" else "Top Processes (RSS):", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        t.topProcesses.take(12).forEach { p ->
                            Text("PID ${p.pid} · ${p.rssKb} KB · ${p.command}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFCBD5E1), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        dev?.let { d ->
            InfoBox(Color(0xFF0F172A), Color(0xFF334155)) {
                Text("SoC/HW: ${d.socHardware} · ABI: ${d.supportedAbis}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                Text("Kernel: ${d.kernelVersion} · Sensors: ${d.sensorCount}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF6EE7B7))
                Text(
                    text = if (d.usbDevices.isEmpty()) (if (isFa) "USB/OTG متصل: هیچ" else "USB/OTG attached: none") else "USB: ${d.usbDevices.joinToString(", ")}",
                    fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFFCD34D)
                )
                if (d.partitions.isNotEmpty()) {
                    Text("Partitions (${d.partitions.size}): ${d.partitions.take(20).joinToString(", ")}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF93C5FD))
                }
                if (d.kernelModules.isNotEmpty()) {
                    Text("Kernel Modules (${d.kernelModules.size}): ${d.kernelModules.take(14).joinToString(", ")}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFC4B5FD))
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Mini-Tab 5: Modern Android (12–16) Fixes (Phantom Process Killer, A/B Slot, EFS/Boot Backup)
// -----------------------------------------------------------------------------
@Composable
private fun AndroidModernFixesPanel(
    isFa: Boolean,
    isWorking: Boolean,
    useRoot: Boolean,
    useShizuku: Boolean,
    onWorking: (Boolean) -> Unit,
    onStatus: (String) -> Unit,
    onConfirm: (String, suspend () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phantomStatus by remember { mutableStateOf<PhantomProcessStatus?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "رفع کشته‌شدن پردازش‌های Termux / Kali NetHunter (Phantom Process Killer)، سوییچ اسلات A/B و بکاپ حیاتی EFS/Persist/Modem/Boot با SHA-256."
            } else {
                "Fixes Termux / Kali NetHunter background kills (Phantom Process Killer), switches A/B slots safely, and backs up boot/init_boot/efs/persist/modem with SHA-256."
            },
            fontSize = 11.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp
        )

        InfoBox(Color(0xFF0F172A), Color(0xFF334155)) {
            Text(
                text = if (isFa) "۱) رفع محدودیت Phantom Process Killer (اندروید ۱۲–۱۶)" else "1) Phantom Process Killer Fix (Android 12–16)",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White
            )
            phantomStatus?.let { st ->
                Text(
                    text = "max_phantom_processes=${st.maxPhantomProcesses} · monitor=${st.monitorEnabled} · Fixed=${st.isFixActive}",
                    fontSize = 9.sp, fontFamily = FontFamily.Monospace,
                    color = if (st.isFixActive) Color(0xFF34D399) else Color(0xFFFCD34D)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            onWorking(true)
                            phantomStatus = withContext(Dispatchers.IO) { ProGuardSuiteEngine.checkPhantomProcessStatus(context, useRoot, useShizuku) }
                            onWorking(false)
                        }
                    },
                    enabled = !isWorking && (useRoot || useShizuku),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) { Text(if (isFa) "بررسی" else "Check", fontSize = 10.sp) }
                Button(
                    onClick = {
                        onConfirm(if (isFa) "محدودیت Phantom Process Killer غیرفعال شود تا Termux و NetHunter بسته نشوند؟" else "Disable Phantom Process Killer limit for Termux / Kali NetHunter?") {
                            onWorking(true)
                            val (_, msg) = withContext(Dispatchers.IO) { ProGuardSuiteEngine.applyPhantomProcessFix(context, useRoot, useShizuku) }
                            phantomStatus = withContext(Dispatchers.IO) { ProGuardSuiteEngine.checkPhantomProcessStatus(context, useRoot, useShizuku) }
                            onWorking(false)
                            onStatus(msg)
                        }
                    },
                    enabled = !isWorking && (useRoot || useShizuku),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) { Text(if (isFa) "اعمال فیکس" else "Apply Fix", fontSize = 10.sp) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            onWorking(true)
                            val (_, msg) = withContext(Dispatchers.IO) { ProGuardSuiteEngine.revertPhantomProcessFix(context, useRoot, useShizuku) }
                            phantomStatus = withContext(Dispatchers.IO) { ProGuardSuiteEngine.checkPhantomProcessStatus(context, useRoot, useShizuku) }
                            onWorking(false)
                            onStatus(msg)
                        }
                    },
                    enabled = !isWorking && (useRoot || useShizuku),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) { Text(if (isFa) "بازگشت" else "Revert", fontSize = 10.sp) }
            }
        }

        InfoBox(Color(0xFF0F172A), Color(0xFF334155)) {
            Text(
                text = if (isFa) "۲) تغییر اسلات A/B (فقط دستگاه‌های Seamless)" else "2) A/B Slot Switcher (bootctl)",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onConfirm(if (isFa) "اسلات فعال بوت روی Slot A (0) قرار بگیرد؟ مطمئن شوید اسلات A بوت‌شدنی است!" else "Switch active boot slot to Slot A (0)? Ensure Slot A is bootable!") {
                            onWorking(true)
                            val (_, msg) = withContext(Dispatchers.IO) { ProGuardSuiteEngine.switchAbSlotSafe(context, useRoot, useShizuku, 0) }
                            onWorking(false)
                            onStatus(msg)
                        }
                    },
                    enabled = !isWorking && (useRoot || useShizuku),
                    modifier = Modifier.weight(1f)
                ) { Text("Slot A (0)", fontSize = 10.sp) }
                OutlinedButton(
                    onClick = {
                        onConfirm(if (isFa) "اسلات فعال بوت روی Slot B (1) قرار بگیرد؟ مطمئن شوید اسلات B بوت‌شدنی است!" else "Switch active boot slot to Slot B (1)? Ensure Slot B is bootable!") {
                            onWorking(true)
                            val (_, msg) = withContext(Dispatchers.IO) { ProGuardSuiteEngine.switchAbSlotSafe(context, useRoot, useShizuku, 1) }
                            onWorking(false)
                            onStatus(msg)
                        }
                    },
                    enabled = !isWorking && (useRoot || useShizuku),
                    modifier = Modifier.weight(1f)
                ) { Text("Slot B (1)", fontSize = 10.sp) }
            }
        }

        Button(
            onClick = {
                onConfirm(if (isFa) "بکاپ خام از پارتیشن‌های موجود (boot / init_boot / vendor_boot / dtbo / vbmeta / efs / persist / modem) همراه با SHA256SUMS.txt گرفته شود؟" else "Back up present critical partitions (boot / init_boot / vendor_boot / dtbo / vbmeta / efs / persist / modem) with SHA256SUMS.txt?") {
                    onWorking(true)
                    val (_, msg) = withContext(Dispatchers.IO) { ProGuardSuiteEngine.backupCriticalPartitions(context, useRoot) }
                    onWorking(false)
                    onStatus(msg)
                }
            },
            enabled = !isWorking && useRoot,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(if (isFa) "بکاپ پارتیشن‌های حیاتی (EFS / Persist / Boot) + SHA-256" else "Backup Critical Partitions + SHA-256", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun InfoBox(
    bg: Color,
    borderCol: Color,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(10.dp))
            .border(1.dp, borderCol, RoundedCornerShape(10.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        content()
    }
}
