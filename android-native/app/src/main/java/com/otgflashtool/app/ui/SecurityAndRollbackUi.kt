package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.otgflashtool.app.tools.DowngradeCheckResult
import com.otgflashtool.app.tools.DowngradeVerdictLevel
import com.otgflashtool.app.tools.SecurityAndRollbackEngine
import com.otgflashtool.app.tools.SecurityStatusSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SecurityMiniTab(val labelFa: String, val labelEn: String) {
    SECURITY_STATUS("وضعیت امنیتی", "Security Status"),
    ROLLBACK_CHECK("بررسی دانگرید", "Rollback Check"),
    SAFE_GUIDE("راهنمای ایمن و رسمی", "Safe & Official Guide")
}

/**
 * Strictly READ-ONLY security status, RO/dm-verity inspector & multi-brand downgrade checker.
 * - Collapsed by default (`initiallyExpanded = false`) -> zero lag when opening parent tab.
 * - Single active mini-tab composed (`when (activeTab)`).
 * - Zero bypasses: never modifies SELinux, RO mounts, AVB, ARB, Binary/Bit, FRP, or IMEI.
 */
@Composable
fun SecurityAndRollbackCard(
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
    var snapshot by remember { mutableStateOf<SecurityStatusSnapshot?>(null) }
    var targetFirmware by remember { mutableStateOf("") }
    var checkResult by remember { mutableStateOf<DowngradeCheckResult?>(null) }

    val useRoot = hasRoot
    val useShizuku = !hasRoot && hasShizuku

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFFF59E0B).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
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
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(21.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFa) {
                            "نمایشگر وضعیت امنیتی و بررسی سازگاری دانگرید (فقط‌خواندنی)"
                        } else {
                            "Security Status & Downgrade Compatibility (Read-Only)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isFa) {
                            "SELinux · dm-verity · EROFS/RO · بیت سامسونگ · ARB شیائومی · راهنمای سیستم‌لس و بازیابی رسمی"
                        } else {
                            "SELinux · dm-verity · EROFS/RO · Samsung Bit · Xiaomi ARB · Systemless & Official Recovery"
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
                    SecurityMiniTab.values().forEachIndexed { idx, tab ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(0xFFD97706) else Color(0xFF1E293B))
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

                when (activeTab) {
                    0 -> SecurityStatusSubTab(
                        isFa = isFa,
                        isWorking = isWorking,
                        snapshot = snapshot,
                        onScan = {
                            scope.launch {
                                isWorking = true
                                try {
                                    snapshot = withContext(Dispatchers.IO) {
                                        SecurityAndRollbackEngine.readSecurityStatus(context, useRoot, useShizuku)
                                    }
                                } finally {
                                    isWorking = false
                                }
                            }
                        }
                    )
                    1 -> DowngradeCheckSubTab(
                        isFa = isFa,
                        isWorking = isWorking,
                        snapshot = snapshot,
                        targetFirmware = targetFirmware,
                        onTargetChange = { targetFirmware = it },
                        checkResult = checkResult,
                        onCheck = {
                            scope.launch {
                                isWorking = true
                                try {
                                    val snap = snapshot ?: withContext(Dispatchers.IO) {
                                        SecurityAndRollbackEngine.readSecurityStatus(context, useRoot, useShizuku)
                                    }.also { snapshot = it }
                                    checkResult = SecurityAndRollbackEngine.evaluateDowngradeCompatibility(snap, targetFirmware)
                                } finally {
                                    isWorking = false
                                }
                            }
                        }
                    )
                    2 -> SafeOfficialGuideSubTab(isFa = isFa)
                }
            }
        }
    }
}

@Composable
private fun SecurityStatusSubTab(
    isFa: Boolean,
    isWorking: Boolean,
    snapshot: SecurityStatusSnapshot?,
    onScan: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "نمایش فقط‌خواندنی وضعیت SELinux، بوت‌لودر، dm-verity و حالت فقط‌خواندنی (RO/EROFS) پارتیشن‌های سیستمی — بدون هیچ تغییر یا دور زدن امنیت دستگاه."
            } else {
                "Read-only view of SELinux, bootloader lock, dm-verity, and RO/EROFS partition states — zero modifications or security bypasses."
            },
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 16.sp
        )

        Button(
            enabled = !isWorking,
            onClick = onScan,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (isFa) "اسکن فقط‌خواندنی وضعیت امنیتی" else "Scan Read-Only Security Status",
                fontSize = 11.sp
            )
        }

        snapshot?.let { s ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = buildString {
                                appendLine("SELinux: ${s.selinuxMode}")
                                appendLine("Verified Boot: ${s.verifiedBootState} · Bootloader: ${s.bootloaderLocked}")
                                appendLine("dm-verity: ${s.dmVerityMode} · vbmeta: ${s.vbmetaDeviceState}")
                                appendLine("Dynamic/Super: ${if (s.dynamicPartitions) "Yes" else "No"} · Slot: ${s.slotSuffix}")
                                appendLine("Patch: ${s.securityPatch} · BL: ${s.bootloaderVersion}")
                                append("Samsung Bit: ${s.samsungBinaryBit} · Xiaomi ARB: ${s.xiaomiArbIndex}")
                            },
                            fontSize = 10.sp,
                            color = Color(0xFFFDE68A),
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 15.sp
                        )
                    }
                    if (s.keyMounts.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = Color(0xFF1E293B))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isFa) "وضعیت پارتیشن‌های سیستمی (RO / RW):" else "System Partition Mount Modes:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            s.keyMounts.forEach { m ->
                                Text(
                                    text = "${m.mountPoint}  [${m.fsType}]  ${m.accessMode.uppercase()}",
                                    fontSize = 9.sp,
                                    color = if (m.isProtectedReadOnly) Color(0xFF93C5FD) else Color(0xFFFCA5A5),
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = if (isFa) {
                    "توصیه امن: به‌جای تغییر مستقیم پارتیشن‌های فقط‌خواندنی (EROFS/dm-verity) یا غیرفعال کردن SELinux، از بخش «ماژول‌ساز سیستم‌لس» در همین تب برای اعمال تغییرات برگشت‌پذیر استفاده کنید."
                } else {
                    "Safe recommendation: Instead of modifying RO/EROFS partitions or disabling SELinux, use the Systemless Mod Builder above for reversible customizations."
                },
                fontSize = 10.sp,
                color = Color(0xFF34D399),
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun DowngradeCheckSubTab(
    isFa: Boolean,
    isWorking: Boolean,
    snapshot: SecurityStatusSnapshot?,
    targetFirmware: String,
    onTargetChange: (String) -> Unit,
    checkResult: DowngradeCheckResult?,
    onCheck: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isFa) {
                "قفل دانگرید (بیت سامسونگ، ARB شیائومی و AVB) سخت‌افزاری/بوت‌لودری است و قابل دور زدن امن نیست. اینجا نام فایل رام مقصد را وارد کنید تا قبل از فلش سازگاری‌اش بررسی شود و گوشی بریک نشود."
            } else {
                "Downgrade locks (Samsung Binary/Bit, Xiaomi ARB, AVB) are hardware/bootloader-enforced and cannot be safely bypassed. Enter a target firmware name below to verify compatibility before flashing."
            },
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            lineHeight = 16.sp
        )

        OutlinedTextField(
            value = targetFirmware,
            onValueChange = { onTargetChange(it.take(96)) },
            label = {
                Text(
                    if (isFa) "نام رام/بیلد مقصد (مثلاً S918BXXS6CXK1 یا anti:4)" else "Target firmware/build (e.g., S918BXXS6CXK1 or anti:4)",
                    fontSize = 10.sp
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = !isWorking,
            onClick = onCheck,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (isFa) "بررسی سازگاری و خطر بریک" else "Check Compatibility & Brick Risk",
                fontSize = 11.sp
            )
        }

        checkResult?.let { r ->
            val borderColor = when (r.level) {
                DowngradeVerdictLevel.SAFE_SAME_OR_NEWER -> Color(0xFF10B981)
                DowngradeVerdictLevel.BLOCKED_OR_BRICK_RISK -> Color(0xFFEF4444)
                DowngradeVerdictLevel.CHECK_MANUALLY -> Color(0xFFF59E0B)
            }
            val icon = when (r.level) {
                DowngradeVerdictLevel.SAFE_SAME_OR_NEWER -> Icons.Default.CheckCircle
                DowngradeVerdictLevel.BLOCKED_OR_BRICK_RISK -> Icons.Default.Warning
                DowngradeVerdictLevel.CHECK_MANUALLY -> Icons.Default.Info
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.2.dp, borderColor, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(icon, contentDescription = null, tint = borderColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isFa) r.titleFa else r.titleEn,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "${r.detectedBrand} · ${r.currentRef} → ${r.targetRef}",
                        fontSize = 9.sp,
                        color = Color(0xFF93C5FD),
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (isFa) r.detailFa else r.detailEn,
                        fontSize = 10.sp,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 15.sp
                    )
                }
            }
        }

        if (snapshot != null) {
            Text(
                text = if (isFa) "خلاصه قوانین دانگرید برندها:" else "Brand Downgrade Rules Summary:",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            SecurityAndRollbackEngine.BRAND_POLICIES.forEach { p ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${p.brand} — ${if (isFa) p.mechanismFa else p.mechanismEn}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A)
                        )
                        Text(
                            text = if (isFa) p.ruleFa else p.ruleEn,
                            fontSize = 9.sp,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeOfficialGuideSubTab(isFa: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val items = if (isFa) {
            listOf(
                "۱) ماژول سیستم‌لس به‌جای دست‌کاری RO / SELinux" to
                    "در اندرویدهای جدید (EROFS / dm-verity)، تغییرات سیستمی را فقط به‌صورت ماژول Magisk / KernelSU / APatch (Systemless) بسازید تا در صورت خطا با یک کلیک یا Safe Mode برگردد و امنیت پایه سیستم حفظ شود.",
                "۲) بکاپ امن قبل از هر فلش (با هش SHA-256)" to
                    "پیش از هر آپدیت یا تغییر رام، از بخش «ابزارهای داخلی تعمیراتی و لینوکس ← پارتیشن و سلامت» از پارتیشن‌های حساس خود دستگاه (boot / init_boot / efs / persist) بکاپ دست‌نخورده بگیرید تا همیشه راه بازگشت سالم داشته باشید.",
                "۳) بازیابی رسمی قفل FRP بعد از ریست کارخانه" to
                    "قفل FRP یک لایه ضدسرقت است و دور زدن آن پشتیبانی نمی‌شود. اگر پس از ریست کارخانه رمز یا ایمیل را فراموش کرده‌اید، از صفحه رسمی بازیابی حساب Google (یا حساب Samsung/Mi/Huawei خود) استفاده کنید یا همراه با فاکتور خرید به مرکز خدمات رسمی برند مراجعه نمایید.",
                "۴) چه زمانی دانگرید بدون دور زدن ممکن است؟" to
                    "در سامسونگ تا زمانی که بیت بوت‌لودر (مثلاً U6) تغییر نکرده باشد می‌توانید به رام قدیمی‌تر هم‌بیت برگردید. در سایر برندها تنها پکیج رسمی Rollback خود سازنده ایمن است."
            )
        } else {
            listOf(
                "1) Systemless Modules instead of RO / SELinux bypasses" to
                    "On modern EROFS / dm-verity devices, keep modifications inside reversible Magisk / KernelSU / APatch systemless modules so Safe Mode can recover cleanly without weakening core OS security.",
                "2) Untouched Partition Backups (with SHA-256)" to
                    "Before any firmware update or test, use the Built-In Service Suite -> lsblk & Health tab right above to save untouched backups of boot/init_boot/efs/persist with SHA256SUMS.txt.",
                "3) Official FRP Account Recovery" to
                    "FRP is an anti-theft lock and cannot be bypassed here. Use Google's (or Samsung/Xiaomi/Huawei's) official account recovery flow, or visit an authorized service center with proof of purchase.",
                "4) When Official Downgrades Work" to
                    "Samsung permits flashing older builds sharing the same bootloader Binary/Bit (e.g., U6 -> U6). On other brands, stick to official OEM Rollback packages where provided."
            )
        }

        items.forEach { (title, body) ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
                    Text(body, fontSize = 10.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp)
                }
            }
        }
    }
}
