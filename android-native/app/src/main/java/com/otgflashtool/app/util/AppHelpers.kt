package com.otgflashtool.app.util

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.TimeZone

data class UpdateCheckResult(
    val currentVersion: String,
    val latestTag: String,
    val releaseUrl: String,
    val isUpdateAvailable: Boolean,
    val releaseNotes: String = ""
)

object UpdateChecker {
    private const val RELEASES_LIST_API = "https://api.github.com/repos/MasterTeniment/otg-flasher-v4/releases?per_page=10"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/MasterTeniment/otg-flasher-v4/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/MasterTeniment/otg-flasher-v4/releases"
    private val SEMVER_REGEX = Regex("""(?i)\bv?(\d+\.\d+(?:\.\d+)?)\b""")

    private fun httpGetJson(url: String, currentVersion: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "OTGFlashTool/${currentVersion.removePrefix("v")}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun toResult(json: JSONObject, currentVersion: String): UpdateCheckResult {
        val rawTag = json.optString("tag_name", "")
        val releaseName = json.optString("name", "")
        val notes = json.optString("body", "")
        val resolvedTag = extractVersionTag(rawTag, releaseName, notes) ?: currentVersion
        val htmlUrl = json.optString("html_url", RELEASES_PAGE_URL).ifBlank { RELEASES_PAGE_URL }
        return UpdateCheckResult(
            currentVersion = currentVersion,
            latestTag = resolvedTag,
            releaseUrl = htmlUrl,
            isUpdateAvailable = isNewerVersion(resolvedTag, currentVersion),
            releaseNotes = notes.take(500)
        )
    }

    fun checkLatestRelease(currentVersion: String): UpdateCheckResult {
        val listCandidate = runCatching {
            val arr = JSONArray(httpGetJson(RELEASES_LIST_API, currentVersion))
            var best: UpdateCheckResult? = null
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) continue
                val candidate = toResult(obj, currentVersion)
                if (best == null || compareSemver(candidate.latestTag, best.latestTag) > 0) {
                    best = candidate
                }
            }
            best
        }.getOrNull()

        if (listCandidate != null) return listCandidate

        val json = JSONObject(httpGetJson(LATEST_RELEASE_API, currentVersion))
        return toResult(json, currentVersion)
    }

    fun extractVersionTag(tagName: String, releaseName: String = "", body: String = ""): String? {
        for (source in listOf(tagName, releaseName, body.lineSequence().take(6).joinToString(" "))) {
            val match = SEMVER_REGEX.find(source)
            if (match != null) {
                return "v${match.groupValues[1]}"
            }
        }
        return null
    }

    fun isNewerVersion(remoteTag: String, localTag: String): Boolean {
        return compareSemver(remoteTag, localTag) > 0
    }

    fun compareSemver(aTag: String, bTag: String): Int {
        val a = parseSemver(aTag)
        val b = parseSemver(bTag)
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    private fun parseSemver(tag: String): List<Int> {
        val extracted = SEMVER_REGEX.find(tag)?.groupValues?.getOrNull(1)
            ?: tag.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        return extracted
            .split('.')
            .map { it.toIntOrNull() ?: 0 }
    }
}

data class SafTreeFileEntry(
    val uri: Uri,
    val name: String,
    val relativePath: String,
    val size: Long,
    val detectedSlot: String?, // BL, AP, CP, CSC, UMS, PIT, ZIP, IMG, APK, or null
    val isHomeCsc: Boolean = false
)

object SafTreeBrowser {
    private val ALLOWED_EXTENSIONS = listOf(
        ".tar.md5", ".tar", ".md5", ".lz4", ".pit", ".zip", ".apk", ".img", ".bin"
    )

    fun listFirmwareFiles(
        resolver: ContentResolver,
        treeUri: Uri,
        maxDepth: Int = 4,
        maxResults: Int = 250
    ): List<SafTreeFileEntry> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return emptyList()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val results = mutableListOf<SafTreeFileEntry>()
        val skippedDirs = setOf(
            "android", "lost.dir", "system volume information", "\$recycle.bin", "trash"
        )

        fun resolveFallbackSize(docUri: Uri, reportedSize: Long): Long {
            if (reportedSize > 0L) return reportedSize
            val afdLen = runCatching {
                resolver.openAssetFileDescriptor(docUri, "r")?.use { it.length } ?: 0L
            }.getOrDefault(0L)
            if (afdLen > 0L) return afdLen
            return runCatching {
                resolver.openFileDescriptor(docUri, "r")?.use { it.statSize } ?: 0L
            }.getOrDefault(0L)
        }

        fun walk(parentDocId: String, prefix: String, depth: Int) {
            if (depth > maxDepth || results.size >= maxResults) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val subDirs = mutableListOf<Pair<String, String>>()

                    while (cursor.moveToNext() && results.size < maxResults) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: continue else continue
                        if (name.startsWith(".")) continue
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < maxDepth && name.lowercase(Locale.US) !in skippedDirs) {
                                val nextPrefix = if (prefix.isEmpty()) name else "$prefix/$name"
                                subDirs.add(docId to nextPrefix)
                            }
                        } else {
                            val lower = name.lowercase(Locale.US)
                            if (ALLOWED_EXTENSIONS.any { lower.endsWith(it) }) {
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                val relPath = if (prefix.isEmpty()) name else "$prefix/$name"
                                val finalSize = resolveFallbackSize(docUri, size)
                                results.add(
                                    SafTreeFileEntry(
                                        uri = docUri,
                                        name = name,
                                        relativePath = relPath,
                                        size = maxOf(0L, finalSize),
                                        detectedSlot = detectSlotHint(name),
                                        isHomeCsc = lower.startsWith("home_csc")
                                    )
                                )
                            }
                        }
                    }

                    for ((subId, subPrefix) in subDirs) {
                        if (results.size >= maxResults) break
                        walk(subId, subPrefix, depth + 1)
                    }
                }
            }
        }

        walk(rootDocId, "", 0)
        return results.sortedWith(compareBy({ slotSortOrder(it.detectedSlot) }, { it.relativePath.lowercase(Locale.US) }))
    }

    fun detectSlotHint(fileName: String): String? {
        val upper = fileName.uppercase(Locale.US)
        return when {
            upper.endsWith(".PIT") -> "PIT"
            upper.endsWith(".ZIP") -> "ZIP"
            upper.endsWith(".APK") -> "APK"
            upper.endsWith(".IMG") -> "IMG"
            upper.endsWith(".TAR") || upper.endsWith(".TAR.MD5") || upper.endsWith(".MD5") || upper.endsWith(".LZ4") -> when {
                upper.startsWith("BL_") || upper.startsWith("BL-") -> "BL"
                upper.startsWith("AP_") || upper.startsWith("AP-") -> "AP"
                upper.startsWith("CP_") || upper.startsWith("CP-") || upper.startsWith("MODEM_") -> "CP"
                upper.startsWith("HOME_CSC_") || upper.startsWith("CSC_") || upper.startsWith("CSC-") -> "CSC"
                upper.startsWith("USERDATA_") || upper.startsWith("UMS_") -> "UMS"
                else -> "AP"
            }
            else -> null
        }
    }

    private fun slotSortOrder(slot: String?): Int = when (slot) {
        "BL" -> 0
        "AP" -> 1
        "CP" -> 2
        "CSC" -> 3
        "UMS" -> 4
        "PIT" -> 5
        "ZIP" -> 6
        "APK" -> 7
        "IMG" -> 8
        else -> 9
    }
}

object DeviceSpecsCollector {
    fun collectHostSpecs(context: Context?, hasUsbHost: Boolean? = null): List<String> {
        val lines = mutableListOf<String>()
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val brand = Build.BRAND.orEmpty().trim()
        val brandPart = if (brand.isNotBlank() && !brand.equals(manufacturer, ignoreCase = true)) " [$brand]" else ""
        lines.add("Host Model: $manufacturer$brandPart ${Build.MODEL} (device=${Build.DEVICE}, product=${Build.PRODUCT})")
        lines.add("Hardware / Board: ${Build.HARDWARE} / ${Build.BOARD}")

        val patch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { "unknown" }
        } else {
            "N/A"
        }
        lines.add("Android OS: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · Security Patch: $patch")
        lines.add("Build ID / Display: ${Build.DISPLAY} (${Build.ID})")
        lines.add("Build Fingerprint: ${Build.FINGERPRINT}")

        val abis = runCatching { Build.SUPPORTED_ABIS.joinToString(", ") }.getOrDefault("unknown")
        val primaryAbi = runCatching { Build.SUPPORTED_ABIS.firstOrNull().orEmpty() }.getOrDefault("")
        val abiNote = if (primaryAbi == "armeabi-v7a") " (32-bit ART)" else if (primaryAbi == "arm64-v8a") " (64-bit ART)" else ""
        lines.add("ABIs: $abis$abiNote · CPU Cores: ${Runtime.getRuntime().availableProcessors()}")

        val kernel = runCatching { System.getProperty("os.version").orEmpty() }.getOrDefault("")
        if (kernel.isNotBlank()) {
            lines.add("Kernel: $kernel")
        }

        if (context != null) {
            runCatching {
                val pm = context.packageManager
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(context.packageName, 0)
                }
                val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkgInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    pkgInfo.versionCode.toLong()
                }
                lines.add("Package: ${context.packageName} · vName=${pkgInfo.versionName} (code=$vCode)")
            }

            runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                if (am != null) {
                    val mi = ActivityManager.MemoryInfo()
                    am.getMemoryInfo(mi)
                    val totalMb = mi.totalMem / (1024L * 1024L)
                    val availMb = mi.availMem / (1024L * 1024L)
                    lines.add("RAM: ${availMb} MB free / ${totalMb} MB total (lowMemory=${mi.lowMemory})")
                }
            }

            val usbHostSupported = hasUsbHost ?: runCatching {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
            }.getOrDefault(false)
            lines.add("USB OTG Host Supported: $usbHostSupported")
        } else if (hasUsbHost != null) {
            lines.add("USB OTG Host Supported: $hasUsbHost")
        }

        val localeTag = runCatching { Locale.getDefault().toLanguageTag() }.getOrDefault(Locale.getDefault().toString())
        val tz = runCatching { TimeZone.getDefault().id }.getOrDefault("unknown")
        lines.add("Locale / TimeZone: $localeTag · $tz")
        return lines
    }

    fun collectHostSummaryText(context: Context?, hasUsbHost: Boolean? = null): String =
        collectHostSpecs(context, hasUsbHost).joinToString("\n")

    /**
     * Collects rich read-only hardware/software specs of the target phone/tablet
     * connected over USB OTG ADB (or Wireless ADB) so Live Logs and Bug Reports
     * include complete diagnostics for BOTH host and target devices.
     */
    fun collectAdbTargetSpecs(
        driverSummary: String,
        adbMode: String,
        adbBanner: String,
        execShell: (String) -> String
    ): List<String> {
        val script = """
            echo "MFG=${'$'}(getprop ro.product.manufacturer 2>/dev/null)"
            echo "BRAND=${'$'}(getprop ro.product.brand 2>/dev/null)"
            echo "MODEL=${'$'}(getprop ro.product.model 2>/dev/null)"
            echo "DEV=${'$'}(getprop ro.product.device 2>/dev/null)"
            echo "PROD=${'$'}(getprop ro.product.name 2>/dev/null)"
            echo "BOARD=${'$'}(getprop ro.product.board 2>/dev/null)"
            echo "PLAT=${'$'}(getprop ro.board.platform 2>/dev/null)"
            echo "HW=${'$'}(getprop ro.hardware 2>/dev/null)"
            echo "MTK=${'$'}(getprop ro.mediatek.platform 2>/dev/null)"
            echo "REL=${'$'}(getprop ro.build.version.release 2>/dev/null)"
            echo "SDK=${'$'}(getprop ro.build.version.sdk 2>/dev/null)"
            echo "PATCH=${'$'}(getprop ro.build.version.security_patch 2>/dev/null)"
            echo "DISP=${'$'}(getprop ro.build.display.id 2>/dev/null)"
            echo "FP=${'$'}(getprop ro.build.fingerprint 2>/dev/null)"
            echo "BL=${'$'}(getprop ro.bootloader 2>/dev/null)"
            echo "BB=${'$'}(getprop gsm.version.baseband 2>/dev/null)"
            echo "ABI=${'$'}(getprop ro.product.cpu.abilist 2>/dev/null)"
            echo "LOCKED=${'$'}(getprop ro.boot.flash.locked 2>/dev/null)"
            echo "VBMETA=${'$'}(getprop ro.boot.vbmeta.device_state 2>/dev/null)"
            echo "OEMSUP=${'$'}(getprop ro.oem_unlock_supported 2>/dev/null)"
            echo "OEMALLOW=${'$'}(getprop sys.oem_unlock_allowed 2>/dev/null)"
            echo "SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null)"
            echo "AB=${'$'}(getprop ro.build.ab_update 2>/dev/null)"
            echo "CSC=${'$'}(getprop ro.csc.sales_code 2>/dev/null)"
            echo "KERN=${'$'}(uname -r 2>/dev/null)"
        """.trimIndent()

        val raw = runCatching { execShell(script) }.getOrDefault("")
        val kv = mutableMapOf<String, String>()
        raw.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                if (v.isNotBlank()) kv[k] = v
            }
        }

        val lines = mutableListOf<String>()
        if (driverSummary.isNotBlank()) {
            lines.add("Target USB Link: $driverSummary · ADB Mode=$adbMode")
        }

        val mfg = kv["MFG"].orEmpty()
        val brand = kv["BRAND"].orEmpty()
        val model = kv["MODEL"].orEmpty()
        val dev = kv["DEV"].orEmpty()
        val prod = kv["PROD"].orEmpty()
        if (mfg.isNotBlank() || model.isNotBlank() || dev.isNotBlank()) {
            val brandPart = if (brand.isNotBlank() && !brand.equals(mfg, ignoreCase = true)) " [$brand]" else ""
            lines.add("Target Model: $mfg$brandPart $model (device=${dev.ifBlank { "?" }}, product=${prod.ifBlank { "?" }})".trim())
        } else if (adbBanner.isNotBlank()) {
            lines.add("Target ADB Banner: $adbBanner")
        }

        val socParts = listOfNotNull(
            kv["PLAT"]?.let { "platform=$it" },
            kv["MTK"]?.let { "mtk=$it" },
            kv["HW"]?.let { "hw=$it" },
            kv["BOARD"]?.let { "board=$it" }
        ).distinct()
        if (socParts.isNotEmpty()) {
            lines.add("Target SoC / Board: ${socParts.joinToString(" · ")}")
        }

        val rel = kv["REL"].orEmpty()
        val sdk = kv["SDK"].orEmpty()
        val patch = kv["PATCH"].orEmpty()
        if (rel.isNotBlank() || sdk.isNotBlank()) {
            val patchStr = if (patch.isNotBlank()) " · Patch: $patch" else ""
            lines.add("Target Android OS: ${rel.ifBlank { "?" }} (SDK ${sdk.ifBlank { "?" }})$patchStr")
        }

        val disp = kv["DISP"].orEmpty()
        val bl = kv["BL"].orEmpty()
        val bb = kv["BB"].orEmpty()
        if (disp.isNotBlank() || bl.isNotBlank() || bb.isNotBlank()) {
            val buildParts = listOfNotNull(
                disp.takeIf { it.isNotBlank() }?.let { "build=$it" },
                bl.takeIf { it.isNotBlank() }?.let { "bl=$it" },
                bb.takeIf { it.isNotBlank() }?.let { "bb=$it" }
            )
            lines.add("Target Build / BL: ${buildParts.joinToString(" · ")}")
        }

        val abi = kv["ABI"].orEmpty()
        val kern = kv["KERN"].orEmpty()
        val csc = kv["CSC"].orEmpty()
        val slot = kv["SLOT"].orEmpty()
        val ab = kv["AB"].orEmpty()
        val extraParts = listOfNotNull(
            abi.takeIf { it.isNotBlank() }?.let { "ABIs=$it" },
            kern.takeIf { it.isNotBlank() }?.let { "kernel=$it" },
            csc.takeIf { it.isNotBlank() }?.let { "CSC=$it" },
            if (slot.isNotBlank() || ab.isNotBlank()) "slot=${slot.ifBlank { "A-only" }} (ab=${ab.ifBlank { "no" }})" else null
        )
        if (extraParts.isNotEmpty()) {
            lines.add("Target Arch / Slot: ${extraParts.joinToString(" · ")}")
        }

        val lockParts = listOfNotNull(
            kv["LOCKED"]?.let { "flash.locked=$it" },
            kv["VBMETA"]?.let { "vbmeta=$it" },
            kv["OEMSUP"]?.let { "oem_unlock_supported=$it" },
            kv["OEMALLOW"]?.let { "oem_unlock_allowed=$it" }
        )
        if (lockParts.isNotEmpty()) {
            lines.add("Target Bootloader Lock Props: ${lockParts.joinToString(" · ")}")
        }

        kv["FP"]?.let { lines.add("Target Fingerprint: $it") }
        return lines
    }
}

object BugReportBuilder {
    fun buildReport(
        appVersion: String,
        hostSpecs: List<String>,
        targetSpecs: List<String>,
        attachedSummary: List<String>,
        userNote: String,
        logs: List<String>,
        lastCrashTrace: String = ""
    ): String {
        val recentLogs = logs.take(120).joinToString("\n").ifBlank { "(No logs recorded)" }
        val hostText = if (hostSpecs.isEmpty()) {
            "Host Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})\nAndroid OS: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        } else {
            hostSpecs.joinToString("\n")
        }
        val targetText = if (targetSpecs.isEmpty()) "None connected" else targetSpecs.joinToString("\n")
        val devicesText = if (attachedSummary.isEmpty()) "None" else attachedSummary.joinToString("\n  - ", prefix = "\n  - ")
        val noteClean = userNote.trim().ifBlank { "(No extra note provided)" }

        return buildString {
            appendLine("=== OTG FlashTool Diagnostic & Bug Report ===")
            appendLine("App Version: $appVersion")
            appendLine()
            appendLine("--- Auto-Detected Host Device Specs ---")
            appendLine(hostText)
            appendLine()
            appendLine("--- Auto-Detected Target / Active Session Specs ---")
            appendLine(targetText)
            appendLine("Attached USB Devices: $devicesText")
            if (lastCrashTrace.isNotBlank()) {
                appendLine()
                appendLine("--- Last Captured Crash Stacktrace ---")
                appendLine(lastCrashTrace.take(6000))
            }
            appendLine()
            appendLine("--- User Description ---")
            appendLine(noteClean)
            appendLine()
            appendLine("--- Recent USB / Protocol Logs ---")
            appendLine(recentLogs)
        }
    }
}
