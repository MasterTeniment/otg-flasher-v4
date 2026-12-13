package com.otgflashtool.app.util

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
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
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/MasterTeniment/otg-flasher-v4/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/MasterTeniment/otg-flasher-v4/releases"

    fun checkLatestRelease(currentVersion: String): UpdateCheckResult {
        val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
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
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", currentVersion)
            val htmlUrl = json.optString("html_url", RELEASES_PAGE_URL)
            val notes = json.optString("body", "").take(500)
            return UpdateCheckResult(
                currentVersion = currentVersion,
                latestTag = tag,
                releaseUrl = htmlUrl,
                isUpdateAvailable = isNewerVersion(tag, currentVersion),
                releaseNotes = notes
            )
        } finally {
            conn.disconnect()
        }
    }

    fun isNewerVersion(remoteTag: String, localTag: String): Boolean {
        val r = parseSemver(remoteTag)
        val l = parseSemver(localTag)
        val maxLen = maxOf(r.size, l.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv > lv) return true
            if (rv < lv) return false
        }
        return false
    }

    private fun parseSemver(tag: String): List<Int> {
        return tag.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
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
