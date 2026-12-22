package com.otgflashtool.app.tools

import android.content.Context
import android.os.Build
import com.otgflashtool.app.root.RootEngine
import com.otgflashtool.app.shizuku.ShizukuEngine
import java.io.File
import java.util.Locale

data class PartitionMountState(
    val mountPoint: String,
    val fsType: String,
    val accessMode: String, // "ro" or "rw"
    val isProtectedReadOnly: Boolean
)

data class SecurityStatusSnapshot(
    val selinuxMode: String,          // Enforcing / Permissive / Disabled / Unknown
    val verifiedBootState: String,    // green / yellow / orange / red / n/a
    val bootloaderLocked: String,     // Locked / Unlocked / Unknown
    val dmVerityMode: String,         // enforcing / logging / disabled / n/a
    val vbmetaDeviceState: String,    // locked / unlocked / n/a
    val dynamicPartitions: Boolean,
    val slotSuffix: String,
    val securityPatch: String,
    val bootloaderVersion: String,
    val xiaomiArbIndex: String,
    val samsungBinaryBit: String,
    val keyMounts: List<PartitionMountState>
)

enum class DowngradeVerdictLevel {
    SAFE_SAME_OR_NEWER,
    BLOCKED_OR_BRICK_RISK,
    CHECK_MANUALLY
}

data class DowngradeCheckResult(
    val detectedBrand: String,
    val currentRef: String,
    val targetRef: String,
    val level: DowngradeVerdictLevel,
    val titleFa: String,
    val titleEn: String,
    val detailFa: String,
    val detailEn: String
)

data class BrandRollbackPolicy(
    val brand: String,
    val mechanismFa: String,
    val mechanismEn: String,
    val ruleFa: String,
    val ruleEn: String
)

/**
 * Strictly READ-ONLY security status & firmware downgrade compatibility inspector.
 * - Zero SELinux modifications (no setenforce).
 * - Zero Read-Only / dm-verity / AVB / EROFS bypasses.
 * - Zero Anti-Rollback / Binary-Bit / FRP / IMEI bypasses.
 * Helps users stay safe from hard-bricks and check whether an official downgrade
 * (e.g., same Samsung Binary/Bit) is permitted by the device's bootloader.
 */
object SecurityAndRollbackEngine {

    private fun getProp(key: String): String = runCatching {
        val c = Class.forName("android.os.SystemProperties")
        (c.getMethod("get", String::class.java, String::class.java).invoke(null, key, "") as? String)
            .orEmpty()
            .trim()
    }.getOrDefault("")

    private fun readPriv(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean,
        script: String,
        timeoutSec: Long = 10L
    ): String {
        return try {
            when {
                useRoot -> RootEngine.execSu(script, timeoutSec).stdout
                useShizuku -> ShizukuEngine.execShell(context, script, timeoutSec).stdout
                else -> ""
            }
        } catch (_: Throwable) {
            ""
        }
    }

    /**
     * Extracts Samsung Binary/Bit character (0-9 or A-Z) from bootloader/build strings
     * such as S918BXXS6CXK1, AP_A546BXXU9..., or N986BXXSB...
     * Standard Samsung scheme: 5th char from end of the 13-char build code right after U/S.
     */
    fun extractSamsungBitChar(value: String): String {
        val up = value.trim().uppercase(Locale.US)
        if (up.isBlank()) return ""
        val regex = Regex("(?:XX|OXM|OTF|ZTO|CHC|TMB|ATT|VZW|KOO|SKC|LUC|KTC|[A-Z]{2,3})[US]([0-9A-Z])[A-Z0-9]{4}")
        val match = regex.find(up)
        if (match != null) return match.groupValues[1]
        // Fallback: look for U/S followed by single digit/letter + 4 trailing chars in tokens
        val fallback = Regex("[A-Z0-9]{5,8}[US]([0-9A-Z])[A-Z]{3}[0-9A-Z]")
        return fallback.find(up)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun samsungBitOrder(bitChar: String): Int? {
        val c = bitChar.trim().uppercase(Locale.US).singleOrNull() ?: return null
        return when (c) {
            in '0'..'9' -> c - '0'
            in 'A'..'Z' -> 10 + (c - 'A')
            else -> null
        }
    }

    fun readSecurityStatus(
        context: Context,
        useRoot: Boolean,
        useShizuku: Boolean
    ): SecurityStatusSnapshot {
        // 1) Read-only SELinux state
        val selinux = run {
            val fromSys = runCatching { File("/sys/fs/selinux/enforce").readText().trim() }.getOrDefault("")
            val fromCmd = if (fromSys.isBlank() && (useRoot || useShizuku)) {
                readPriv(context, useRoot, useShizuku, "getenforce 2>/dev/null || cat /sys/fs/selinux/enforce 2>/dev/null").trim()
            } else {
                ""
            }
            val raw = (fromSys.ifBlank { fromCmd }).lowercase(Locale.US)
            when {
                raw == "1" || raw.contains("enforcing") -> "Enforcing"
                raw == "0" || raw.contains("permissive") -> "Permissive"
                raw.contains("disabled") -> "Disabled"
                else -> "Enforcing (Restricted / Unknown)"
            }
        }

        val verified = getProp("ro.boot.verifiedbootstate").ifBlank { "n/a" }
        val lockRaw = getProp("ro.boot.flash.locked")
        val vbmetaState = getProp("ro.boot.vbmeta.device_state").ifBlank { "n/a" }
        val lockLabel = when {
            lockRaw == "1" || vbmetaState.equals("locked", ignoreCase = true) -> "Locked"
            lockRaw == "0" || vbmetaState.equals("unlocked", ignoreCase = true) -> "Unlocked"
            else -> "Unknown"
        }

        val verity = getProp("ro.boot.veritymode").ifBlank { "n/a" }
        val dynamic = getProp("ro.boot.dynamic_partitions").equals("true", ignoreCase = true)
        val slot = getProp("ro.boot.slot_suffix").ifBlank { "A-only" }
        val patch = if (Build.VERSION.SDK_INT >= 23) Build.VERSION.SECURITY_PATCH else "n/a"
        val bootloader = getProp("ro.bootloader").ifBlank { getProp("ro.build.display.id").ifBlank { "n/a" } }
        val arb = getProp("ro.boot.arb_ver")
            .ifBlank { getProp("ro.boot.anti_rollback_index") }
            .ifBlank { getProp("ro.boot.anti") }
            .ifBlank { "n/a" }

        val isSamsung = Build.MANUFACTURER.contains("samsung", ignoreCase = true) ||
            Build.BRAND.contains("samsung", ignoreCase = true)
        val samBit = if (isSamsung) {
            extractSamsungBitChar(bootloader)
                .ifBlank { extractSamsungBitChar(Build.DISPLAY) }
                .ifBlank { "n/a" }
        } else {
            "n/a"
        }

        // 2) Read-only mount inspection for /, /system, /vendor, /product, /system_ext, /odm
        val mountText = runCatching { File("/proc/mounts").readText() }.getOrDefault("")
            .ifBlank {
                if (useRoot || useShizuku) readPriv(context, useRoot, useShizuku, "cat /proc/mounts 2>/dev/null") else ""
            }
        val targets = setOf("/", "/system", "/system_root", "/vendor", "/product", "/system_ext", "/odm")
        val seen = mutableSetOf<String>()
        val mounts = mountText.lines().mapNotNull { line ->
            val cols = line.trim().split(Regex("\\s+"))
            if (cols.size < 4) return@mapNotNull null
            val mp = cols[1]
            if (mp !in targets || !seen.add(mp)) return@mapNotNull null
            val fs = cols[2]
            val opts = cols[3].split(",")
            val mode = if ("rw" in opts) "rw" else "ro"
            val protectedRo = mode == "ro" || fs.equals("erofs", ignoreCase = true) || fs.equals("squashfs", ignoreCase = true)
            PartitionMountState(mp, fs, mode, protectedRo)
        }.sortedBy { it.mountPoint }

        return SecurityStatusSnapshot(
            selinuxMode = selinux,
            verifiedBootState = verified,
            bootloaderLocked = lockLabel,
            dmVerityMode = verity,
            vbmetaDeviceState = vbmetaState,
            dynamicPartitions = dynamic,
            slotSuffix = slot,
            securityPatch = patch,
            bootloaderVersion = bootloader,
            xiaomiArbIndex = arb,
            samsungBinaryBit = samBit,
            keyMounts = mounts
        )
    }

    fun evaluateDowngradeCompatibility(
        status: SecurityStatusSnapshot,
        targetInput: String
    ): DowngradeCheckResult {
        val brand = Build.MANUFACTURER.ifBlank { Build.BRAND }.ifBlank { "Android" }
        val cleanTarget = targetInput.trim()
        val isSamsung = brand.contains("samsung", ignoreCase = true)
        val isXiaomi = brand.contains("xiaomi", ignoreCase = true) ||
            brand.contains("redmi", ignoreCase = true) ||
            brand.contains("poco", ignoreCase = true)

        if (cleanTarget.isBlank()) {
            return DowngradeCheckResult(
                detectedBrand = brand,
                currentRef = if (isSamsung) "Bit ${status.samsungBinaryBit} (${status.bootloaderVersion})" else "Patch ${status.securityPatch}",
                targetRef = "—",
                level = DowngradeVerdictLevel.CHECK_MANUALLY,
                titleFa = "نام فایل رام یا بیلد مقصد را وارد کنید",
                titleEn = "Enter target firmware name or build string",
                detailFa = "این ابزار قفل دانگرید سخت‌افزاری را دور نمی‌زند؛ فقط قبل از فلش بررسی می‌کند که آیا نسخه مقصد با بوت‌لودر فعلی سازگار است تا گوشی بریک نشود.",
                detailEn = "This tool never bypasses bootloader/hardware rollback protection; it checks compatibility before flashing to help prevent bricks."
            )
        }

        // Samsung Binary / Bit check
        if (isSamsung) {
            val curBit = status.samsungBinaryBit
            val tgtBit = extractSamsungBitChar(cleanTarget)
            val curOrd = samsungBitOrder(curBit)
            val tgtOrd = samsungBitOrder(tgtBit)
            if (curOrd != null && tgtOrd != null) {
                return when {
                    tgtOrd < curOrd -> DowngradeCheckResult(
                        detectedBrand = brand,
                        currentRef = "Binary/Bit $curBit (${status.bootloaderVersion})",
                        targetRef = "Binary/Bit $tgtBit ($cleanTarget)",
                        level = DowngradeVerdictLevel.BLOCKED_OR_BRICK_RISK,
                        titleFa = "مسدود و خطر بریک (بیت مقصد پایین‌تر است)",
                        titleEn = "Blocked — Lower Samsung Binary/Bit",
                        detailFa = "بیت گوشی شما $curBit و بیت رام مقصد $tgtBit است. بوت‌لودر سامسونگ (SW REV CHECK) سخت‌افزاری اجازه دانگرید به بیت پایین‌تر را نمی‌دهد و امکان دور زدن امن آن وجود ندارد. فقط رام‌های با بیت $curBit یا بالاتر را فلش کنید.",
                        detailEn = "Your device is on Binary/Bit $curBit while the target firmware is Binary/Bit $tgtBit. Samsung's bootloader strictly rejects lower bits (SW REV CHECK FAIL) and cannot be safely bypassed. Only flash Bit $curBit or higher."
                    )
                    tgtOrd == curOrd -> DowngradeCheckResult(
                        detectedBrand = brand,
                        currentRef = "Binary/Bit $curBit",
                        targetRef = "Binary/Bit $tgtBit ($cleanTarget)",
                        level = DowngradeVerdictLevel.SAFE_SAME_OR_NEWER,
                        titleFa = "مجاز از نظر بیت بوت‌لودر (هم‌بیت است!)",
                        titleEn = "Same Binary/Bit — Official Downgrade Allowed",
                        detailFa = "هر دو رام روی بیت $curBit هستند؛ بنابراین در سامسونگ معمولاً بدون هیچ دور زدنی می‌توانید به نسخه اندروید یا آپدیت قدیمی‌ترِ هم‌بیت برگردید (حتماً از داده‌ها بکاپ بگیرید و CSC سازگار انتخاب کنید).",
                        detailEn = "Both builds share Binary/Bit $curBit, so Samsung normally allows flashing an older build on the same bit without any bypass. Always back up data first."
                    )
                    else -> DowngradeCheckResult(
                        detectedBrand = brand,
                        currentRef = "Binary/Bit $curBit",
                        targetRef = "Binary/Bit $tgtBit ($cleanTarget)",
                        level = DowngradeVerdictLevel.SAFE_SAME_OR_NEWER,
                        titleFa = "بیت مقصد جدیدتر است (ارتقا)",
                        titleEn = "Newer Binary/Bit (Upgrade)",
                        detailFa = "بیت مقصد ($tgtBit) از فعلی ($curBit) بالاتر است. توجه کنید پس از ارتقا به بیت $tgtBit دیگر نمی‌توانید به رام‌های بیت $curBit برگردید!",
                        detailEn = "Target Bit ($tgtBit) is higher than current ($curBit). Note: once upgraded, returning to Bit $curBit will be permanently blocked."
                    )
                }
            }
        }

        // Xiaomi Anti-Rollback check if user includes arb/anti number
        if (isXiaomi) {
            val curArb = status.xiaomiArbIndex.toIntOrNull()
            val tgtArb = Regex("(?:arb|anti)[\\s:_-]*(\\d+)", RegexOption.IGNORE_CASE)
                .find(cleanTarget)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (curArb != null && tgtArb != null) {
                return if (tgtArb < curArb) {
                    DowngradeCheckResult(
                        detectedBrand = brand,
                        currentRef = "ARB $curArb",
                        targetRef = "ARB $tgtArb ($cleanTarget)",
                        level = DowngradeVerdictLevel.BLOCKED_OR_BRICK_RISK,
                        titleFa = "خطر شدید بریک (Anti-Rollback)",
                        titleEn = "High Hard-Brick Risk (Anti-Rollback)",
                        detailFa = "شاخص ARB گوشی شما $curArb و فایل مقصد $tgtArb است. فلش رام با ARB پایین‌تر روی شیائومی باعث هارد-بریک (قفل روی EDL) می‌شود و راه دور زدن امن ندارد.",
                        detailEn = "Device ARB is $curArb while target is $tgtArb. Flashing lower ARB firmware on Xiaomi triggers a hard brick (EDL lock) with no safe bypass."
                    )
                } else {
                    DowngradeCheckResult(
                        detectedBrand = brand,
                        currentRef = "ARB $curArb",
                        targetRef = "ARB $tgtArb ($cleanTarget)",
                        level = DowngradeVerdictLevel.SAFE_SAME_OR_NEWER,
                        titleFa = "سازگار از نظر Anti-Rollback",
                        titleEn = "ARB Compatible",
                        detailFa = "شاخص ARB مقصد ($tgtArb) کوچک‌تر از مقدار فعلی ($curArb) نیست.",
                        detailEn = "Target ARB ($tgtArb) is not lower than device ARB ($curArb)."
                    )
                }
            }
        }

        // Generic security patch date check (YYYY-MM-DD or YYYY-MM)
        val dateRegex = Regex("(20\\d{2})[-_]?(0[1-9]|1[0-2])(?:[-_]?(0[1-9]|[12]\\d|3[01]))?")
        val tgtDateMatch = dateRegex.find(cleanTarget)
        val curDateMatch = dateRegex.find(status.securityPatch)
        if (tgtDateMatch != null && curDateMatch != null) {
            val curYm = (curDateMatch.groupValues[1] + curDateMatch.groupValues[2]).toIntOrNull()
            val tgtYm = (tgtDateMatch.groupValues[1] + tgtDateMatch.groupValues[2]).toIntOrNull()
            if (curYm != null && tgtYm != null && tgtYm < curYm) {
                return DowngradeCheckResult(
                    detectedBrand = brand,
                    currentRef = "Patch ${status.securityPatch}",
                    targetRef = "${tgtDateMatch.groupValues[1]}-${tgtDateMatch.groupValues[2]}",
                    level = DowngradeVerdictLevel.CHECK_MANUALLY,
                    titleFa = "هشدار دانگرید: تاریخ پچ مقصد قدیمی‌تر است",
                    titleEn = "Downgrade Warning: Older Security Patch",
                    detailFa = "قبل از فلش حتماً وضعیت قفل بوت‌لودر (${status.bootloaderLocked}) و شاخص rollback_index سازنده را بررسی کنید؛ در بسیاری از برندها با بوت‌لودر قفل، نصب پچ قدیمی‌تر مسدود یا باعث بوت‌لوپ می‌شود.",
                    detailEn = "Target security patch appears older than current. Verify bootloader lock (${status.bootloaderLocked}) and OEM rollback index before flashing."
                )
            }
        }

        return DowngradeCheckResult(
            detectedBrand = brand,
            currentRef = if (isSamsung) "Bit ${status.samsungBinaryBit}" else "Patch ${status.securityPatch}",
            targetRef = cleanTarget,
            level = DowngradeVerdictLevel.CHECK_MANUALLY,
            titleFa = "نیاز به بررسی دستی نسخه بوت‌لودر",
            titleEn = "Manual Bootloader Version Check Needed",
            detailFa = "الگوی بیت/ARB از رشته واردشده استخراج نشد. نسخه کامل بیلد (مثل S918BXXS6CXK1 یا anti:4) را وارد کنید تا دقیق مقایسه شود.",
            detailEn = "Could not parse a Binary/Bit or ARB index from the entered string. Paste a full firmware build name (e.g., S918BXXS6CXK1 or anti:4)."
        )
    }

    val BRAND_POLICIES: List<BrandRollbackPolicy> = listOf(
        BrandRollbackPolicy(
            brand = "Samsung",
            mechanismFa = "قفل باینری / بیت بوت‌لودر (SW REV CHECK)",
            mechanismEn = "Bootloader Binary / Bit Fuse (SW REV CHECK)",
            ruleFa = "دانگرید به بیت پایین‌تر به‌صورت سخت‌افزاری مسدود است. فقط رام‌های هم‌بیت (مثلاً U6 به U6) مجاز و قابل فلش هستند.",
            ruleEn = "Lower Binary/Bit is hardware-blocked. Downgrading within the SAME bit (e.g., U6 -> U6) is normally allowed."
        ),
        BrandRollbackPolicy(
            brand = "Xiaomi / Redmi / POCO",
            mechanismFa = "شاخص Anti-Rollback (ARB eFuse)",
            mechanismEn = "Anti-Rollback Index (ARB eFuse)",
            ruleFa = "فلش رام رسمی با ARB پایین‌تر حتی با بوت‌لودر آنلاک می‌تواند گوشی را هارد-بریک کند. فقط رام هم‌ARB یا بالاتر امن است.",
            ruleEn = "Flashing lower ARB can hard-brick even with unlocked bootloader. Only same or higher ARB is safe."
        ),
        BrandRollbackPolicy(
            brand = "Google Pixel & AOSP",
            mechanismFa = "AVB rollback_index",
            mechanismEn = "AVB rollback_index",
            ruleFa = "با بوت‌لودر قفل، نصب پچ امنیتی قدیمی‌تر مسدود است؛ برای برخی نسخه‌ها باز کردن بوت‌لودر (با پاک شدن کامل دیتا) طبق مستندات رسمی گوگل انجام می‌شود.",
            ruleEn = "Locked bootloader rejects older rollback_index builds. Check official factory image release notes before downgrading."
        ),
        BrandRollbackPolicy(
            brand = "OnePlus / OPPO / Realme",
            mechanismFa = "بررسی نسخه بوت‌لودر و Anti-Rollback کوالکام/مدیاتک",
            mechanismEn = "Bootloader & QFPROM/MTK Rollback Guard",
            ruleFa = "دانگرید معمولاً فقط با پکیج رسمی Rollback خود سازنده (و پاک شدن اطلاعات) امن است.",
            ruleEn = "Use only official OEM Rollback packages where offered; forcing older partitions risks bricking."
        ),
        BrandRollbackPolicy(
            brand = "Huawei / Honor / Motorola / Sony",
            mechanismFa = "بررسی امضا و شماره نسخه پلتفرم در بوت‌لودر",
            mechanismEn = "Signed Bootloader Version Checks",
            ruleFa = "تنها روش امن، ابزار رسمی Rollback/Backup سازنده است؛ دست‌کاری غیرمجاز بوت‌لودر قفل‌شده پشتیبانی نمی‌شود.",
            ruleEn = "Stick to official OEM downgrade/rollback paths where supported."
        )
    )
}
