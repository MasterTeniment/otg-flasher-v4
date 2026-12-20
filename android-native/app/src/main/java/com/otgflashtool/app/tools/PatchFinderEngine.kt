package com.otgflashtool.app.tools

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import com.otgflashtool.app.root.RootEngine
import java.io.File
import java.security.MessageDigest
import java.util.Locale

enum class PatchCategory(
    val labelFa: String,
    val labelEn: String,
    val colorHex: Long
) {
    ALL("همه", "All", 0xFF64748B),
    BOOTLOADER_OEM("آنلاک بوت‌لودر و OEM", "Bootloader & OEM", 0xFFF59E0B),
    ROOT_BOOT("روت و کرنل (Magisk/KSU)", "Root & Boot Patch", 0xFF10B981),
    DM_VERITY_AVB("dm-verity و AVB/vbmeta", "dm-verity & AVB", 0xFF06B6D4),
    SECURITY_FRP_BACKUP("پشتیبان و فایل سرویس FRP", "FRP / Lock Backups", 0xFFEF4444),
    RECOVERY_ROM("ریکاوری و رام کاستوم", "Recovery & ROM", 0xFF8B5CF6),
    MODEM_EFS_NV("مودم، EFS، IMEI و CSC", "Modem / EFS / CSC", 0xFF3B82F6),
    DRIVER_UNBRICK("آنبریک و فایل‌های سرویس", "Unbrick & Chipset", 0xFFEC4899),
    OTHER_PATCH("سایر پچ‌ها و آرشیوها", "Other Patches", 0xFF94A3B8)
}

data class DiscoveredPatchFile(
    val id: String,
    val name: String,
    val displayPath: String,
    val sizeBytes: Long,
    val category: PatchCategory,
    val formatHint: String,
    val uri: Uri?,
    val rootAbsPath: String? = null,
    val sha256Short: String = "",
    val matchedTags: List<String> = emptyList()
)

object PatchFinderEngine {

    private val PATCH_EXTENSIONS = listOf(
        ".tar.md5", ".tar", ".md5", ".lz4", ".img", ".bin", ".zip", ".apk",
        ".pit", ".pac", ".ftf", ".xml", ".txt", ".prop", ".sh", ".qcn", ".elf", ".mbn", ".sin"
    )

    private val ROOT_SCAN_DIRS = listOf(
        "/sdcard/Download",
        "/sdcard/OTGFlashTool",
        "/sdcard/Documents",
        "/sdcard/TWRP",
        "/sdcard/Fox",
        "/sdcard/PBRP",
        "/sdcard/SwiftBackup",
        "/data/adb/modules"
    )

    fun classifyFile(fileName: String, relativePath: String = ""): Pair<PatchCategory, List<String>> {
        val text = "$relativePath/$fileName".lowercase(Locale.US)
        val tags = mutableListOf<String>()

        fun has(vararg words: String): Boolean {
            val hits = words.filter { text.contains(it) }
            tags.addAll(hits)
            return hits.isNotEmpty()
        }

        // Order matters: more specific security/patch categories first
        if (has("frp", "persistent", "locksettings", "gatekeeper", "reactivation", "kg_bypass", "kgstate", "mdm")) {
            return PatchCategory.SECURITY_FRP_BACKUP to tags.distinct()
        }
        if (has("vbmeta", "dm-verity", "dm_verity", "dmverity", "verity", "forceencrypt", "no-verity", "noverity", "avb", "disabled_verity", "dfe", "dtbo")) {
            return PatchCategory.DM_VERITY_AVB to tags.distinct()
        }
        if (has("magisk", "kernelsu", "ksu", "apatch", "shamiko", "zygisk", "lsposed", "playintegrity", "pif", "tricky", "safetynet", "patched_boot", "magisk_patched", "init_boot", "boot_patch", "supersu")) {
            return PatchCategory.ROOT_BOOT to tags.distinct()
        }
        if (has("unlock", "bootloader", "oem_unlock", "oeminfo", "oem.img", "secoem", "eng_boot", "engboot", "bl_", "lk.img", "lk.bin", "preloader", "aboot", "xbl", "abl", "sbl", "tz.img", "keymaster")) {
            return PatchCategory.BOOTLOADER_OEM to tags.distinct()
        }
        if (has("twrp", "orangefox", "ofox", "pbrp", "shrp", "pitchblack", "recovery", "vendor_boot", "lineage", "crdroid", "evolution", "pixelos", "gapps", "nikgapps", "mindthegapps", "gsi")) {
            return PatchCategory.RECOVERY_ROM to tags.distinct()
        }
        if (has("efs", "sec_efs", "nvram", "nvdata", "nvcfg", "qcn", "modem", "cp_", "csc", "home_csc", "omc", "optics", "prism", "persist.img", "fsg", "fsc", "proinfo", "imei", "baseband")) {
            return PatchCategory.MODEM_EFS_NV to tags.distinct()
        }
        if (has("firehose", "prog_emmc", "prog_ufs", "rawprogram", "patch0", "scatter", "mtk_allinone", "da_", "auth_sv5", "edl", "brom", "spd_", "update.app", ".pac", ".pit", ".ftf", "unbrick")) {
            return PatchCategory.DRIVER_UNBRICK to tags.distinct()
        }
        if (has("patch", "fix", "bypass", "spoof", "debloat", "build.prop", "system.prop", "module", "tweak", "boot.img")) {
            return PatchCategory.OTHER_PATCH to tags.distinct()
        }
        return PatchCategory.OTHER_PATCH to emptyList()
    }

    fun detectMagicFormat(header: ByteArray, readCount: Int, fileName: String): String {
        val lower = fileName.lowercase(Locale.US)
        if (readCount >= 4) {
            if (header[0] == 0x3A.toByte() && header[1] == 0xFF.toByte() && header[2] == 0x26.toByte() && header[3] == 0xED.toByte()) {
                return "Android Sparse"
            }
            if (header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() && header[2] == 0x03.toByte() && header[3] == 0x04.toByte()) {
                return if (lower.endsWith(".apk")) "APK Package" else "ZIP Archive"
            }
            if (header[0] == 0x04.toByte() && header[1] == 0x22.toByte() && header[2] == 0x4D.toByte() && header[3] == 0x18.toByte()) {
                return "LZ4 Compressed"
            }
            if (header[0] == 0x7F.toByte() && header[1] == 0x45.toByte() && header[2] == 0x4C.toByte() && header[3] == 0x46.toByte()) {
                return "ELF Binary"
            }
            if (String(header, 0, 4, Charsets.US_ASCII) == "AVB0") {
                return "AVB0 / vbmeta"
            }
        }
        if (readCount >= 8 && String(header, 0, 8, Charsets.US_ASCII) == "ANDROID!") {
            return "Android Boot Img"
        }
        if (readCount >= 2 && header[0] == 0x1F.toByte() && header[1] == 0x8B.toByte()) {
            return "GZIP Archive"
        }
        return when {
            lower.endsWith(".tar.md5") || lower.endsWith(".tar") -> "Odin TAR"
            lower.endsWith(".prop") -> "Properties"
            lower.endsWith(".xml") -> "XML Script"
            lower.endsWith(".sh") -> "Shell Script"
            lower.endsWith(".txt") -> "Text / Scatter"
            lower.endsWith(".img") || lower.endsWith(".bin") -> "Raw Image"
            lower.endsWith(".pit") -> "PIT Layout"
            lower.endsWith(".qcn") -> "QCN Backup"
            else -> fileName.substringAfterLast('.', "file").uppercase(Locale.US)
        }
    }

    /**
     * Scans a user-chosen SAF directory tree (no root, no MANAGE_EXTERNAL_STORAGE required).
     */
    fun scanSafTreeForPatches(
        resolver: ContentResolver,
        treeUri: Uri,
        maxDepth: Int = 5,
        maxResults: Int = 500
    ): List<DiscoveredPatchFile> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return emptyList()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val out = mutableListOf<DiscoveredPatchFile>()
        val skipped = setOf("lost.dir", "system volume information", "\$recycle.bin", "trash", ".thumbnails")

        fun readHeader(docUri: Uri): String {
            return runCatching {
                resolver.openInputStream(docUri)?.use { input ->
                    val buf = ByteArray(32)
                    val r = input.read(buf)
                    if (r > 0) buf to r else null
                }
            }.getOrNull()?.let { (buf, r) -> detectMagicFormat(buf, r, docUri.lastPathSegment.orEmpty()) } ?: ""
        }

        fun walk(parentId: String, prefix: String, depth: Int) {
            if (depth > maxDepth || out.size >= maxResults) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            val proj = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )
            runCatching {
                resolver.query(childrenUri, proj, null, null, null)?.use { c ->
                    val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val dirs = mutableListOf<Pair<String, String>>()

                    while (c.moveToNext() && out.size < maxResults) {
                        val docId = if (idIdx >= 0) c.getString(idIdx) ?: continue else continue
                        val name = if (nameIdx >= 0) c.getString(nameIdx) ?: continue else continue
                        if (name.startsWith(".")) continue
                        val mime = if (mimeIdx >= 0) c.getString(mimeIdx).orEmpty() else ""
                        val size = if (sizeIdx >= 0 && !c.isNull(sizeIdx)) c.getLong(sizeIdx) else 0L

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < maxDepth && name.lowercase(Locale.US) !in skipped) {
                                dirs.add(docId to if (prefix.isEmpty()) name else "$prefix/$name")
                            }
                        } else {
                            val lower = name.lowercase(Locale.US)
                            val extMatch = PATCH_EXTENSIONS.any { lower.endsWith(it) }
                            val (cat, tags) = classifyFile(name, prefix)
                            if (extMatch || tags.isNotEmpty()) {
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                val rel = if (prefix.isEmpty()) name else "$prefix/$name"
                                val fmt = if (size > 0 && size <= 1024L * 1024L * 2048L) {
                                    readHeader(docUri).ifBlank { detectMagicFormat(ByteArray(0), 0, name) }
                                } else {
                                    detectMagicFormat(ByteArray(0), 0, name)
                                }
                                out.add(
                                    DiscoveredPatchFile(
                                        id = docUri.toString(),
                                        name = name,
                                        displayPath = rel,
                                        sizeBytes = maxOf(0L, size),
                                        category = cat,
                                        formatHint = fmt,
                                        uri = docUri,
                                        matchedTags = tags
                                    )
                                )
                            }
                        }
                    }

                    for ((subId, subPrefix) in dirs) {
                        if (out.size >= maxResults) break
                        walk(subId, subPrefix, depth + 1)
                    }
                }
            }
        }

        walk(rootDocId, "", 0)
        return out.sortedWith(compareBy<DiscoveredPatchFile> { it.category.ordinal }.thenBy { it.name.lowercase(Locale.US) })
    }

    /**
     * Deep-scans common Android patch/backup folders using Root (`su` or Shizuku Root uid=0).
     */
    fun scanDeviceWithRoot(
        context: Context,
        useShizukuRoot: Boolean,
        maxResults: Int = 350,
        onLog: (String) -> Unit
    ): List<DiscoveredPatchFile> {
        val dirsArg = ROOT_SCAN_DIRS.joinToString(" ") { "'$it'" }
        val script = """
            if [ "${'$'}(id -u)" != "0" ]; then echo "ERR_NO_ROOT"; exit 2; fi
            COUNT=0
            for d in $dirsArg; do
              [ -d "${'$'}d" ] || continue
              find "${'$'}d" -maxdepth 4 -type f \( \
                -iname "*.img" -o -iname "*.zip" -o -iname "*.tar" -o -iname "*.md5" -o -iname "*.lz4" \
                -o -iname "*.bin" -o -iname "*.pit" -o -iname "*.pac" -o -iname "*.qcn" -o -iname "*.prop" \
                -o -iname "*.mbn" -o -iname "*.elf" -o -iname "*patch*" -o -iname "*vbmeta*" -o -iname "*frp*" \
                -o -iname "*verity*" -o -iname "*unlock*" -o -iname "*magisk*" -o -iname "*scatter*" -o -iname "*efs*" \
              \) 2>/dev/null | head -n $maxResults | while IFS= read -r f; do
                SZ=${'$'}(stat -c %s "${'$'}f" 2>/dev/null || wc -c < "${'$'}f" 2>/dev/null || echo 0)
                echo "${'$'}SZ|${'$'}f"
              done
            done | head -n $maxResults
        """.trimIndent()

        val res = RootEngine.execPrivileged(context, useShizukuRoot, script, 30L)
        if (!res.isSuccess || res.stdout.contains("ERR_NO_ROOT")) {
            throw IllegalStateException("اسکن عمیق روت نیازمند دسترسی uid=0 است: ${res.combined}")
        }
        val items = mutableListOf<DiscoveredPatchFile>()
        val seen = mutableSetOf<String>()
        res.stdout.lineSequence().forEach { line ->
            val sep = line.indexOf('|')
            if (sep <= 0) return@forEach
            val size = line.substring(0, sep).trim().toLongOrNull() ?: 0L
            val path = line.substring(sep + 1).trim()
            if (path.isBlank() || !seen.add(path)) return@forEach
            val name = path.substringAfterLast('/')
            val parent = path.substringBeforeLast('/', "")
            val (cat, tags) = classifyFile(name, parent)
            val fileObj = File(path)
            val uri = runCatching { if (fileObj.canRead()) Uri.fromFile(fileObj) else null }.getOrNull()
            items.add(
                DiscoveredPatchFile(
                    id = "root:$path",
                    name = name,
                    displayPath = path,
                    sizeBytes = maxOf(0L, size),
                    category = cat,
                    formatHint = detectMagicFormat(ByteArray(0), 0, name),
                    uri = uri,
                    rootAbsPath = path,
                    matchedTags = tags
                )
            )
        }
        onLog("Patch Finder (Root Deep Scan): ${items.size} فایل یافت شد.")
        return items.sortedWith(compareBy<DiscoveredPatchFile> { it.category.ordinal }.thenBy { it.name.lowercase(Locale.US) })
    }

    fun computeSha256Short(
        context: Context,
        useShizukuRoot: Boolean,
        item: DiscoveredPatchFile
    ): String {
        if (item.uri != null && item.uri.scheme == "content") {
            context.contentResolver.openInputStream(item.uri)?.use { inp ->
                val md = MessageDigest.getInstance("SHA-256")
                val buf = ByteArray(128 * 1024)
                while (true) {
                    val r = inp.read(buf)
                    if (r <= 0) break
                    md.update(buf, 0, r)
                }
                return md.digest().joinToString("") { "%02x".format(it) }.take(24) + "…"
            }
        }
        if (!item.rootAbsPath.isNullOrBlank()) {
            val safe = item.rootAbsPath.replace("'", "'\\''")
            val res = RootEngine.execPrivileged(context, useShizukuRoot, "sha256sum '$safe' 2>/dev/null || toybox sha256sum '$safe' 2>/dev/null", 30L)
            val hash = res.stdout.trim().substringBefore(' ').trim()
            if (hash.length >= 16) return hash.take(24) + "…"
        }
        return "N/A"
    }
}
