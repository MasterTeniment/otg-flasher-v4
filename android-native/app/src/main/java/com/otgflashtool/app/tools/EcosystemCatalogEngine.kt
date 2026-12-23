package com.otgflashtool.app.tools

import java.net.URLEncoder
import java.util.Locale

enum class EcosystemTabCategory(
    val labelFa: String,
    val labelEn: String
) {
    ALL("همه", "All"),
    CUSTOM_OEM_UI("رابط‌های کاستوم (One UI و...)", "Custom OEM UIs"),
    CUSTOM_ROMS("کاستوم رام‌ها", "Custom ROMs"),
    CUSTOM_KERNELS("کاستوم کرنل", "Custom Kernels"),
    ALT_OS_NETHUNTER("کالی و سیستم‌عامل‌ها", "NetHunter & Alt OS"),
    ROOT_FILES("فایل‌های روت", "Root Files"),
    ONLINE_PATCHES("فایندر پچ اینترنت", "Online Patches")
}

enum class MaintenanceStatus(val labelFa: String, val labelEn: String, val colorHex: Long) {
    ACTIVE("فعال", "Active", 0xFF10B981),
    COMMUNITY("انجمن‌محور", "Community", 0xFF38BDF8),
    EXPERIMENTAL("آزمایشی / نادر", "Experimental / Rare", 0xFFA855F7),
    LEGACY("قدیمی / متوقف", "Legacy / Discontinued", 0xFFF59E0B),
    AVOID_WARNING("هشدار امنیتی", "Avoid / Warning", 0xFFEF4444)
}

data class CatalogSearchLink(
    val labelFa: String,
    val labelEn: String,
    val url: String,
    val isUnofficialWeb: Boolean = false
)

data class CustomRomCatalogItem(
    val id: String,
    val name: String,
    val family: String,
    val status: MaintenanceStatus,
    val summaryFa: String,
    val summaryEn: String,
    val officialUrl: String,
    val searchKeyword: String,
    val tags: List<String> = emptyList()
)

data class CustomKernelCatalogItem(
    val id: String,
    val name: String,
    val typeLabel: String,
    val status: MaintenanceStatus,
    val summaryFa: String,
    val summaryEn: String,
    val officialUrl: String,
    val searchKeyword: String,
    val supportsKernelSuNote: Boolean = false
)

data class AltMobileOsItem(
    val id: String,
    val name: String,
    val categoryLabelFa: String,
    val categoryLabelEn: String,
    val status: MaintenanceStatus,
    val summaryFa: String,
    val summaryEn: String,
    val compatibilityFa: String,
    val compatibilityEn: String,
    val officialUrl: String,
    val searchKeyword: String,
    val isFeatured: Boolean = false
)

data class RootMethodCatalogItem(
    val id: String,
    val name: String,
    val androidRange: String,
    val status: MaintenanceStatus,
    val isOpenSource: Boolean,
    val isLegacyOrWarning: Boolean,
    val summaryFa: String,
    val summaryEn: String,
    val warningFa: String = "",
    val warningEn: String = "",
    val officialUrl: String,
    val searchKeyword: String,
    val hasDownloadableLink: Boolean = true
)

data class OnlinePatchCategoryItem(
    val id: String,
    val titleFa: String,
    val titleEn: String,
    val summaryFa: String,
    val summaryEn: String,
    val officialUrl: String,
    val searchKeywords: String,
    val colorHex: Long
)

data class CustomOemUiItem(
    val id: String,
    val name: String,
    val brandKey: String,        // e.g., "Samsung", "Xiaomi", "OnePlus/OPPO", "Nothing", etc.
    val uiFamily: String,        // e.g., "One UI Port / Mod", "HyperOS / MIUI"
    val status: MaintenanceStatus,
    val summaryFa: String,
    val summaryEn: String,
    val officialUrl: String,
    val searchKeyword: String,
    val accentHex: Long = 0xFF38BDF8
)

object EcosystemCatalogEngine {

    private fun enc(raw: String): String = URLEncoder.encode(raw.trim(), "UTF-8")

    fun buildDeviceQueryLabel(profile: DeviceSpecProfile): String {
        val parts = listOf(profile.brand, profile.model, profile.codename)
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("Android Device", ignoreCase = true) && !it.equals("USB Target", ignoreCase = true) }
            .distinct()
        return parts.joinToString(" ").ifBlank { profile.codename.ifBlank { "android" } }
    }

    data class SearchProviderSpec(
        val id: String,
        val labelFa: String,
        val labelEn: String
    )

    val WEB_SEARCH_PROVIDERS: List<SearchProviderSpec> = listOf(
        SearchProviderSpec("tg", "+ تلگرام (کانال‌ها)", "+ Telegram"),
        SearchProviderSpec("tg_ddg", "تلگرام (DDG)", "Telegram (DDG)"),
        SearchProviderSpec("xda", "جستجوی XDA", "XDA Forums"),
        SearchProviderSpec("google", "گوگل (وب)", "Google (Web)"),
        SearchProviderSpec("ddg", "DuckDuckGo", "DuckDuckGo"),
        SearchProviderSpec("github", "GitHub", "GitHub"),
        SearchProviderSpec("sf", "SourceForge", "SourceForge"),
        SearchProviderSpec("afh", "AFH", "AFH"),
        SearchProviderSpec("4pda", "4PDA", "4PDA")
    )

    val CARD_SEARCH_PROVIDERS: List<SearchProviderSpec> = listOf(
        WEB_SEARCH_PROVIDERS[0], // tg
        WEB_SEARCH_PROVIDERS[2], // xda
        WEB_SEARCH_PROVIDERS[3], // google
        WEB_SEARCH_PROVIDERS[5]  // github
    )

    /**
     * Public FOSS Telegram channel search link (uses public t.me/s/ web index — zero API keys or scraping).
     * Always marked isUnofficialWeb = true so the UI displays a clear verification warning.
     */
    fun buildTelegramChannelSearchLink(
        deviceProfile: DeviceSpecProfile,
        itemKeyword: String,
        suffix: String = ""
    ): CatalogSearchLink = buildSingleWebSearchLink("tg", deviceProfile, itemKeyword, suffix)

    fun buildSingleWebSearchLink(
        providerId: String,
        deviceProfile: DeviceSpecProfile,
        itemKeyword: String,
        suffix: String = ""
    ): CatalogSearchLink {
        val dev = buildDeviceQueryLabel(deviceProfile)
        val fullQuery = "$dev $itemKeyword $suffix".trim()
        val codeOnly = "${deviceProfile.codename.ifBlank { deviceProfile.modelFallback() }} $itemKeyword $suffix".trim()
        return when (providerId) {
            "tg" -> CatalogSearchLink("کانال‌های تلگرام (t.me)", "Telegram Channels (t.me)", "https://www.google.com/search?q=${enc("site:t.me/s/ $fullQuery")}", true)
            "tg_ddg" -> CatalogSearchLink("تلگرام در DuckDuckGo", "Telegram (DuckDuckGo)", "https://duckduckgo.com/?q=${enc("site:t.me $fullQuery")}", true)
            "xda" -> CatalogSearchLink("جستجوی XDA", "XDA Forums", "https://xdaforums.com/search/?q=${enc(fullQuery)}", true)
            "google" -> CatalogSearchLink("گوگل (تمام وب)", "Google (Web)", "https://www.google.com/search?q=${enc("$fullQuery download")}", true)
            "ddg" -> CatalogSearchLink("DuckDuckGo", "DuckDuckGo", "https://duckduckgo.com/?q=${enc("$fullQuery download")}", true)
            "github" -> CatalogSearchLink("GitHub", "GitHub", "https://github.com/search?q=${enc(codeOnly)}&type=repositories", true)
            "sf" -> CatalogSearchLink("SourceForge", "SourceForge", "https://sourceforge.net/directory/?q=${enc(codeOnly)}", true)
            "afh" -> CatalogSearchLink("AndroidFileHost", "AFH", "https://www.google.com/search?q=${enc("site:androidfilehost.com $codeOnly")}", true)
            else -> CatalogSearchLink("انجمن 4PDA", "4PDA", "https://www.google.com/search?q=${enc("site:4pda.to $fullQuery")}", true)
        }
    }

    /**
     * Generates Official + Community + Telegram + Unofficial Web-Wide search links for any ROM, Kernel, OS, or Patch.
     * Any link with isUnofficialWeb = true must trigger a visible warning notice in the UI.
     */
    fun buildWebSearchLinks(
        deviceProfile: DeviceSpecProfile,
        itemKeyword: String,
        suffix: String = ""
    ): List<CatalogSearchLink> = WEB_SEARCH_PROVIDERS.map { p ->
        buildSingleWebSearchLink(p.id, deviceProfile, itemKeyword, suffix)
    }

    private fun DeviceSpecProfile.modelFallback(): String = model.ifBlank { "android" }

    // -------------------------------------------------------------------------
    // 1. Worldwide Custom ROM Directory (48+ ROMs — mainstream, privacy, OEM & legacy)
    // -------------------------------------------------------------------------
    val ALL_WORLD_ROMS: List<CustomRomCatalogItem> = listOf(
        CustomRomCatalogItem("lineageos", "LineageOS", "AOSP / Lineage", MaintenanceStatus.ACTIVE,
            "پایدارترین و پرپشتیبانی‌ترین کاستوم رام دنیا با آپدیت‌های منظم و امنیت بالا.",
            "Most widely supported, clean, stable open-source custom ROM.",
            "https://download.lineageos.org/", "LineageOS", listOf("stable", "battery", "official")),
        CustomRomCatalogItem("crdroid", "crDroid Android", "Lineage Base", MaintenanceStatus.ACTIVE,
            "بر پایه LineageOS با بیشترین امکانات شخصی‌سازی، سرعت و بهینه‌سازی رم.",
            "LineageOS-based ROM with rich customization and smooth performance.",
            "https://crdroid.net/dl.php", "crDroid", listOf("features", "gaming")),
        CustomRomCatalogItem("evox", "Evolution X", "Pixel / AOSP", MaintenanceStatus.ACTIVE,
            "ظاهر پیکسل به‌همراه تنظیمات پیشرفته دوربین، تم و گیمینگ.",
            "Pixel-style UI with deep customization and gaming tweaks.",
            "https://evolution-x.org/", "Evolution X", listOf("pixel", "gapps")),
        CustomRomCatalogItem("pixelos", "PixelOS", "Pixel / AOSP", MaintenanceStatus.ACTIVE,
            "تجربه خالص و سبک گوگل پیکسل با GApps داخلی و پایداری عالی.",
            "Clean Google Pixel experience with built-in GApps.",
            "https://pixelos.net/", "PixelOS", listOf("pixel", "clean")),
        CustomRomCatalogItem("pixelexperience", "Pixel Experience", "Pixel / AOSP", MaintenanceStatus.LEGACY,
            "یکی از محبوب‌ترین رام‌های کلاسیک پیکسل (توسعه اصلی متوقف شده ولی بیلدهای قدیمی و غیررسمی فراوان دارد).",
            "Classic Pixel-style ROM (main project ended; many archived & unofficial builds).",
            "https://get.pixelexperience.org/", "Pixel Experience", listOf("pixel", "legacy")),
        CustomRomCatalogItem("aospa", "Paranoid Android (AOSPA)", "CAF / CLO", MaintenanceStatus.ACTIVE,
            "مبتنی بر CodeLinaro/Qualcomm با بهینه‌سازی عالی روی تراشه‌های اسنپدراگون.",
            "CLO/Qualcomm-tuned ROM delivering snappy performance on Snapdragon devices.",
            "https://paranoidandroid.co/", "Paranoid Android AOSPA", listOf("snapdragon", "smooth")),
        CustomRomCatalogItem("risingos", "RisingOS / RisingOS Revived", "Lineage Base", MaintenanceStatus.ACTIVE,
            "رابط کاربری مدرن با قابلیت‌های بسیار زیاد، شخصی‌سازی لاک‌اسکرین و تم.",
            "Feature-packed ROM with rich lockscreen, statusbar, and theme engines.",
            "https://github.com/RisingOS-Revived", "RisingOS", listOf("features", "ui")),
        CustomRomCatalogItem("derpfest", "DerpFest", "AOSP", MaintenanceStatus.ACTIVE,
            "رام بسیار روان با تنظیمات کاربردی و پشتیبانی خوب برای گوشی‌های شیائومی و وان‌پلاس.",
            "Smooth customizable ROM with strong Xiaomi, POCO & OnePlus support.",
            "https://derpfest.org/", "DerpFest", listOf("aosp", "features")),
        CustomRomCatalogItem("matrixx", "Project Matrixx", "Lineage Base", MaintenanceStatus.ACTIVE,
            "مدرن، پرسرعت و مجهز به امکانات سفارشی‌سازی ظاهری و بهینه‌سازی باتری.",
            "Stylish customizable ROM with solid performance tuning.",
            "https://www.projectmatrixx.org/", "Project Matrixx", listOf("ui", "features")),
        CustomRomCatalogItem("infinityx", "Project Infinity X", "AOSP", MaintenanceStatus.ACTIVE,
            "رام جدید و محبوب با تم‌های جذاب، روانی عالی و بروزرسانی‌های مکرر.",
            "Fast-growing custom ROM focused on polish, features & stability.",
            "https://projectinfinity-x.com/", "Project Infinity X", listOf("active", "ui")),
        CustomRomCatalogItem("axionos", "AxionOS", "Lineage Base", MaintenanceStatus.ACTIVE,
            "بهینه‌سازی‌شده برای سرعت بالا، انیمیشن‌های روان و عملکرد گیمینگ.",
            "Performance-oriented Lineage-based ROM with responsive animations.",
            "https://github.com/AxionAOSP", "AxionOS", listOf("gaming", "fast")),
        CustomRomCatalogItem("mistos", "MistOS", "AOSP", MaintenanceStatus.ACTIVE,
            "طراحی مینیمال، شخصی‌سازی کنترل‌شده و مصرف باتری پایین.",
            "Clean aesthetic ROM with balanced customization and battery life.",
            "https://sourceforge.net/projects/mistos/", "MistOS", listOf("clean", "battery")),
        CustomRomCatalogItem("elixir", "Project Elixir", "AOSP", MaintenanceStatus.COMMUNITY,
            "طراحی بسیار شیک و نزدیک به اندروید خام با شخصی‌سازی تمیز.",
            "Minimal Pixel-like ROM with curated UI enhancements.",
            "https://projectelixiros.com/", "Project Elixir", listOf("minimal", "pixel")),
        CustomRomCatalogItem("yaap", "YAAP (Yet Another AOSP)", "AOSP", MaintenanceStatus.ACTIVE,
            "تمرکز ویژه روی سرعت واقعی، پایداری طولانی و بدون شلوغی اضافه.",
            "No-bloat AOSP ROM focused on speed, stability & quick updates.",
            "https://github.com/yaap", "YAAP ROM", listOf("minimal", "fast")),
        CustomRomCatalogItem("alphadroid", "AlphaDroid", "crDroid / Lineage", MaintenanceStatus.ACTIVE,
            "ترکیبی از ثبات Lineage، امکانات crDroid و طراحی جذاب.",
            "Refined blend of Lineage stability and deep crDroid styling.",
            "https://sourceforge.net/projects/alphadroid-project/", "AlphaDroid", listOf("ui", "features")),
        CustomRomCatalogItem("voltageos", "VoltageOS", "AOSP", MaintenanceStatus.ACTIVE,
            "رام خالص، بدون GApps، سبک و مناسب کاربران علاقه‌مند به حریم خصوصی.",
            "Pure, lightweight vanilla AOSP ROM ideal for privacy-minded users.",
            "https://voltage-os.sourceforge.io/", "VoltageOS", listOf("vanilla", "clean")),
        CustomRomCatalogItem("awakenos", "AwakenOS", "AOSP", MaintenanceStatus.COMMUNITY,
            "رابط کاربری شیک و عملکرد پایدار روی میان‌رده‌ها و پرچم‌داران.",
            "Clean design focused on fluidity and daily-driver stability.",
            "https://awakenos.vercel.app/", "AwakenOS", listOf("ui", "daily")),
        CustomRomCatalogItem("superioros", "SuperiorOS", "AOSP", MaintenanceStatus.ACTIVE,
            "رام سبک با امکانات ضروری بدون افت سرعت.",
            "Snappy ROM with carefully picked extra features.",
            "https://superioros.org/", "SuperiorOS", listOf("clean", "features")),
        CustomRomCatalogItem("afterlife", "AfterLife Project", "AOSP", MaintenanceStatus.COMMUNITY,
            "محبوب در جامعه آسیا و XDA با ظاهر مدرن و قابلیت‌های فراوان.",
            "Popular community ROM with modern visual flair and tweaks.",
            "https://afterlifeos.com/", "AfterLife ROM", listOf("community", "ui")),
        CustomRomCatalogItem("orionos", "OrionOS", "AOSP", MaintenanceStatus.COMMUNITY,
            "سریع، سبک و مجهز به تنظیمات متنوع نوار وضعیت و تم.",
            "Lightweight ROM with clean custom controls.",
            "https://github.com/OrionOS-Project", "OrionOS", listOf("community", "light")),
        CustomRomCatalogItem("lunarisos", "LunarisOS", "AOSP", MaintenanceStatus.COMMUNITY,
            "رام جدید و خوش‌ساخت با شخصی‌سازی مدرن و آپدیت‌های منظم.",
            "Modern community-built AOSP ROM with polished theming.",
            "https://sourceforge.net/projects/lunaris-aosp/", "LunarisOS", listOf("community")),
        CustomRomCatalogItem("blissroms", "BlissROMs", "AOSP", MaintenanceStatus.ACTIVE,
            "پشتیبانی از گوشی‌ها و تبلت‌ها با تنظیمات عمیق رابط کاربری.",
            "Customizable ROM supporting both phones and tablets.",
            "https://blissroms.org/", "BlissROM", listOf("tablet", "features")),
        CustomRomCatalogItem("cherishos", "CherishOS", "AOSP", MaintenanceStatus.COMMUNITY,
            "شخصی‌سازی کامل با پایداری روزمره و تنوع بالای تم.",
            "Feature-rich community ROM with flexible UI options.",
            "https://cherishos.com/", "CherishOS", listOf("features")),
        CustomRomCatalogItem("ancientos", "AncientOS", "AOSP", MaintenanceStatus.COMMUNITY,
            "طراحی خاص و منحصربه‌فرد با تم‌های متفاوت و ابزارهای کاربردی.",
            "Distinctive themed ROM with custom icons and layouts.",
            "https://ancientrom.xyz/", "AncientOS", listOf("theme")),
        CustomRomCatalogItem("arrowos", "ArrowOS", "AOSP", MaintenanceStatus.LEGACY,
            "بسیار سبک، بدون اضافهات و عالی برای عمر باتری گوشی‌های میان‌رده.",
            "Ultra-clean, fast AOSP ROM loved for strong battery life.",
            "https://arrowos.net/", "ArrowOS", listOf("battery", "legacy")),
        CustomRomCatalogItem("havocos", "Havoc-OS", "AOSP", MaintenanceStatus.LEGACY,
            "از پرطرفدارترین رام‌های چند سال اخیر با تنظیمات بی‌شمار.",
            "Iconic feature-rich ROM with countless legacy & unofficial builds.",
            "https://havoc-os.com/", "Havoc-OS", listOf("features", "legacy")),
        CustomRomCatalogItem("dotos", "DotOS (Droid On Time)", "AOSP", MaintenanceStatus.LEGACY,
            "مشهور به رابط کاربری متفاوت و طراحی زیبای پنل تنظیمات.",
            "Known for its signature redesigned settings and dashboard UI.",
            "https://droidontime.com/", "DotOS", listOf("ui", "legacy")),
        CustomRomCatalogItem("corvusos", "CorvusOS", "AOSP", MaintenanceStatus.LEGACY,
            "رام تخصصی گیمینگ با تمرکز روی فریم‌ریت و کاهش لگ.",
            "Gaming-focused ROM with performance profiles and FPS tuning.",
            "https://www.corvusrom.com/", "CorvusOS", listOf("gaming", "legacy")),
        CustomRomCatalogItem("nusantara", "Nusantara Project", "AOSP", MaintenanceStatus.LEGACY,
            "رام محبوب برای گوشی‌های شیائومی و ریلمی با امکانات کاربردی.",
            "Widely ported ROM especially popular on Xiaomi & Realme phones.",
            "https://nusantaraproject.com/", "Nusantara Project", listOf("xiaomi", "legacy")),
        CustomRomCatalogItem("sparkos", "SparkOS", "AOSP", MaintenanceStatus.LEGACY,
            "رام تمیز و روان با تم‌های زیبا و تنظیمات خوب.",
            "Sleek customizable ROM with many unofficial device ports.",
            "https://spark-os.live/", "SparkOS", listOf("ui", "legacy")),
        CustomRomCatalogItem("stagos", "StagOS", "AOSP", MaintenanceStatus.COMMUNITY,
            "مینیمال و نزدیک به AOSP با تنظیمات مختصر و کاربردی.",
            "Minimalist AOSP experience with subtle quality-of-life extras.",
            "https://stag-os.org/", "StagOS", listOf("minimal")),
        CustomRomCatalogItem("aicp", "AICP", "Lineage Base", MaintenanceStatus.COMMUNITY,
            "از قدیمی‌ترین و ریشه‌دارترین کاستوم رام‌های اندروید.",
            "Long-running Android Ice Cold Project with rich history.",
            "https://dwnld.aicp-rom.com/", "AICP ROM", listOf("classic")),
        CustomRomCatalogItem("omnirom", "OmniROM", "AOSP", MaintenanceStatus.ACTIVE,
            "رام پایدار و مستقل با پشتیبانی ویژه از ASUS، وان‌پلاس و تبلت‌ها.",
            "Independent open-source ROM strong on ASUS & tablet builds.",
            "https://dl.omnirom.org/", "OmniROM", listOf("stable")),
        CustomRomCatalogItem("resurrection", "Resurrection Remix (RR)", "Lineage Base", MaintenanceStatus.LEGACY,
            "رام افسانه‌ای پر از تنظیمات برای گوشی‌های قدیمی‌تر اندروید ۷ تا ۱۱.",
            "Legendary customization ROM for Android 7–11 era devices.",
            "https://get.resurrectionremix.com/", "Resurrection Remix", listOf("legacy", "features")),
        CustomRomCatalogItem("carbonrom", "CarbonROM", "AOSP", MaintenanceStatus.COMMUNITY,
            "سریع، پایدار و دارای سابقه‌ای طولانی در XDA.",
            "Classic fast AOSP-based ROM with clean add-ons.",
            "https://carbonrom.org/", "CarbonROM", listOf("classic")),
        CustomRomCatalogItem("slimroms", "SlimROMs", "AOSP", MaintenanceStatus.LEGACY,
            "مخصوص گوشی‌های قدیمی با رم کم و فضای ذخیره‌سازی محدود.",
            "Ultra-lightweight legacy ROM tailored for low-RAM devices.",
            "https://slimroms.org/", "SlimROM", listOf("legacy", "light")),
        CustomRomCatalogItem("mokee", "MoKee Open Source", "Lineage Base", MaintenanceStatus.LEGACY,
            "رام سابقاً بسیار محبوب با پشتیبانی قوی برای مدل‌های چینی و قدیمی.",
            "Archived ROM with broad legacy Asian/Chinese device support.",
            "https://download.mokeedev.com/", "MoKee ROM", listOf("legacy")),
        CustomRomCatalogItem("syberia", "Syberia Project", "AOSP", MaintenanceStatus.COMMUNITY,
            "ترکیب سادگی و تنظیمات ضروری با مصرف باتری بهینه.",
            "Balanced AOSP ROM focusing on smooth everyday use.",
            "https://syberiaos.com/", "SyberiaOS", listOf("balanced")),
        CustomRomCatalogItem("octavios", "OctaviOS", "AOSP", MaintenanceStatus.LEGACY,
            "رام زیبا و سبک با پشتیبانی گسترده غیررسمی روی XDA.",
            "Polished legacy ROM with numerous XDA unofficial builds.",
            "https://octavi-os.com/", "OctaviOS", listOf("legacy")),
        CustomRomCatalogItem("nameless", "Nameless AOSP", "AOSP / CLO", MaintenanceStatus.ACTIVE,
            "محبوب‌ترین رام برای گوشی‌های OnePlus جدید (8/9/10/11/12).",
            "Well-known polished AOSP ROM especially popular on OnePlus.",
            "https://sourceforge.net/projects/nameless-aosp/", "Nameless AOSP", listOf("oneplus")),
        CustomRomCatalogItem("bananadroid", "BananaDroid", "AOSP", MaintenanceStatus.COMMUNITY,
            "رام جامعه با امکانات فراوان و بروزرسانی‌های خوب روی مدیاتک/کوالکام.",
            "Community ROM popular across Snapdragon & MediaTek phones.",
            "https://github.com/bananadroid", "BananaDroid", listOf("community")),
        CustomRomCatalogItem("pixelplusui", "PixelPlusUI", "Pixel / AOSP", MaintenanceStatus.LEGACY,
            "رام سبک با رابط کاربری پیکسل و ابزارهای مفید اضافه.",
            "Pixel-style ROM with extra utility tweaks.",
            "https://ppui.site/", "PixelPlusUI", listOf("pixel", "legacy")),
        CustomRomCatalogItem("grapheneos", "GrapheneOS", "Hardened Privacy", MaintenanceStatus.ACTIVE,
            "رتبه اول امنیت و حریم خصوصی موبایل (مخصوص گوشی‌های Google Pixel با امکان قفل مجدد بوت‌لودر).",
            "Hardened privacy OS exclusive to Google Pixels with re-lockable Verified Boot.",
            "https://grapheneos.org/releases", "GrapheneOS", listOf("privacy", "pixel")),
        CustomRomCatalogItem("calyxos", "CalyxOS", "Privacy / microG", MaintenanceStatus.ACTIVE,
            "حریم خصوصی بالا با microG اختیاری برای Pixel، Fairphone و Motorola.",
            "Privacy-first OS with optional microG for Pixel, Fairphone & Moto.",
            "https://calyxos.org/", "CalyxOS", listOf("privacy", "microg")),
        CustomRomCatalogItem("eos", "/e/OS (Murena)", "De-Googled", MaintenanceStatus.ACTIVE,
            "اندروید بدون گوگل با microG داخلی و پشتیبانی عالی برای ده‌ها مدل گوشی.",
            "De-Googled Android with built-in microG and broad device support.",
            "https://doc.e.foundation/devices", "e/OS Murena", listOf("privacy", "degoogled")),
        CustomRomCatalogItem("iodeos", "iodéOS", "De-Googled", MaintenanceStatus.ACTIVE,
            "رام حریم‌خصوصی با فایروال و مسدودکننده ردیاب داخلی.",
            "De-Googled Lineage-based OS with built-in tracker blocker.",
            "https://iode.tech/iodeos-official-images/", "iodeOS", listOf("privacy")),
        CustomRomCatalogItem("divestos", "DivestOS", "Hardened Privacy", MaintenanceStatus.LEGACY,
            "رام امنیتی سبک برای طیف بسیار وسیعی از گوشی‌های قدیمی و جدید (بایگانی‌شده).",
            "Hardened privacy ROM supporting a huge list of legacy phones (archived).",
            "https://divestos.org/", "DivestOS", listOf("privacy", "legacy")),
        CustomRomCatalogItem("los_microg", "LineageOS for microG", "De-Googled", MaintenanceStatus.ACTIVE,
            "همان LineageOS رسمی به‌همراه microG و پشتیبانی امضای جعلی از پیش نصب‌شده.",
            "Official LineageOS forks prebuilt with microG & signature spoofing.",
            "https://lineage.microg.org/", "LineageOS microG", listOf("privacy", "microg")),
        CustomRomCatalogItem("xiaomieu", "Xiaomi.eu (MIUI / HyperOS)", "Xiaomi Stock Mod", MaintenanceStatus.ACTIVE,
            "بهترین رام بر پایه رام چین شیائومی/ردمی/پوکو؛ بدون تبلیغات و با دوربین کامل.",
            "Debloated China-base MIUI/HyperOS ROM with full camera & Google services.",
            "https://xiaomi.eu/community/", "xiaomi.eu", listOf("xiaomi", "hyperos")),
        CustomRomCatalogItem("un1ca", "UN1CA (OneUI Mod)", "Samsung OneUI", MaintenanceStatus.ACTIVE,
            "پورت فوق‌العاده محبوب One UI جدید سامسونگ (همراه با Galaxy AI) برای سری S و A.",
            "Popular debloated Samsung One UI port for Galaxy S & A series.",
            "https://github.com/salvo-giangrieco/UN1CA", "UN1CA ROM", listOf("samsung", "oneui")),
        CustomRomCatalogItem("noble_rom", "Noble ROM (OneUI)", "Samsung OneUI", MaintenanceStatus.COMMUNITY,
            "آوردن One UI جدید به گوشی‌های قدیمی‌تر سامسونگ (S9/S10/Note9/Note10).",
            "Brings newer Samsung One UI versions to legacy Galaxy S/Note phones.",
            "https://xdaforums.com/search/?q=Noble+ROM", "Noble ROM", listOf("samsung", "oneui")),
        CustomRomCatalogItem("beyondrom", "BeyondROM", "Samsung OneUI", MaintenanceStatus.COMMUNITY,
            "رام One UI سبک‌شده و بدون برنامه اضافی برای گوشی‌های سامسونگ.",
            "Debloated, smooth stock-based One UI ROM for Galaxy devices.",
            "https://xdaforums.com/search/?q=BeyondROM", "BeyondROM", listOf("samsung")),
        CustomRomCatalogItem("treble_gsi", "Project Treble GSI (همه گوشی‌ها)", "Universal GSI", MaintenanceStatus.ACTIVE,
            "اگر رام اختصاصی برای گوشی‌ات وجود ندارد، با TrebleDroid / AndyYan / phh-Treble تقریباً روی هر گوشی Treble (از جمله مدیاتک و آنلاک‌شده‌ها) نصب می‌شود.",
            "Universal system image for any Project Treble device (LineageOS/crDroid/EvolutionX/PixelOS GSI).",
            "https://sourceforge.net/projects/andyyan-gsi/files/", "GSI Treble", listOf("universal", "mtk", "gsi"))
    )

    // -------------------------------------------------------------------------
    // 2. Worldwide Custom Kernel Catalog (GKI, non-GKI, Performance, Battery, NetHunter & KernelSU)
    // -------------------------------------------------------------------------
    val CUSTOM_KERNELS: List<CustomKernelCatalogItem> = listOf(
        CustomKernelCatalogItem("gki_wild_ksu", "Wild Kernels (GKI + KernelSU/SUSFS)", "GKI 5.10–6.6", MaintenanceStatus.ACTIVE,
            "کرنل‌های آماده GKI (اندروید ۱۲ تا ۱۵) با پشتیبانی داخلی از KernelSU، KernelSU-Next و SUSFS.",
            "Prebuilt GKI kernels (5.10 / 5.15 / 6.1 / 6.6) with built-in KernelSU & SUSFS.",
            "https://github.com/WildKernels", "Wild Kernels GKI KernelSU", supportsKernelSuNote = true),
        CustomKernelCatalogItem("anykernel3", "AnyKernel3 (نصب‌کننده همگانی)", "Flasher Template", MaintenanceStatus.ACTIVE,
            "اکثر کاستوم کرنل‌ها در قالب ZIP سازگار با AnyKernel3 منتشر می‌شوند تا روی رام فعلی‌تان از طریق TWRP/OrangeFox یا Kernel Flasher نصب شوند.",
            "Standard ZIP packaging used by most custom kernels for TWRP/OrangeFox flashing.",
            "https://github.com/osm0sis/AnyKernel3", "AnyKernel3 kernel", supportsKernelSuNote = true),
        CustomKernelCatalogItem("nethunter_kernel", "Kali NetHunter Kernel", "Pentest / HID / Wi-Fi", MaintenanceStatus.ACTIVE,
            "کرنل اختصاصی Kali NetHunter با پشتیبانی از مانیتور مود کارت Wi-Fi خارجی، تزریق بسته، USB HID و BadUSB.",
            "Custom NetHunter kernel enabling external Wi-Fi monitor mode, injection & USB HID.",
            "https://gitlab.com/kalilinux/nethunter/build-scripts/kali-nethunter-kernels", "NetHunter kernel", supportsKernelSuNote = false),
        CustomKernelCatalogItem("elementalx", "ElementalX Kernel", "Performance / Stability", MaintenanceStatus.ACTIVE,
            "یکی از قدیمی‌ترین و مطمئن‌ترین کرنل‌ها برای Pixel، OnePlus و Nexus با تمرکز روی مصرف باتری و کنترل دقیق.",
            "Renowned stable kernel for Pixel, OnePlus & Nexus with fine-tuned controls.",
            "https://elementalx.org/", "ElementalX kernel"),
        CustomKernelCatalogItem("francokernel", "Franco Kernel (FK)", "Battery / Smoothness", MaintenanceStatus.LEGACY,
            "کرنل محبوب برای عمر باتری عالی در گوشی‌های OnePlus، Pixel و Xiaomi قدیمی‌تر.",
            "Famous battery-friendly kernel widely ported for older flagships.",
            "https://francokernel.app/", "Franco Kernel"),
        CustomKernelCatalogItem("bluspark", "blu_spark Kernel", "OnePlus / Pixel", MaintenanceStatus.ACTIVE,
            "مشهور به ثبات بالا، مصرف باتری متعادل و تاخیر کم روی گوشی‌های OnePlus و Pixel.",
            "Ultra-stable low-latency kernel popular on OnePlus & Google Pixel.",
            "https://github.com/engstk", "blu_spark kernel"),
        CustomKernelCatalogItem("sultan", "Sultan Kernel", "Pixel / OnePlus", MaintenanceStatus.ACTIVE,
            "بهینه‌سازی عمیق، حذف کدهای اضافی و پایداری فوق‌العاده برای Pixel (معمولاً بدون امکانات روت).",
            "Tightly optimized, clean kernel known for smooth Pixel performance.",
            "https://xdaforums.com/search/?q=Sultan+Kernel", "Sultan kernel"),
        CustomKernelCatalogItem("kirisakura", "Kirisakura Kernel", "Pixel / Flagships", MaintenanceStatus.ACTIVE,
            "کرنل پیشرفته مخصوص سری Google Pixel با پشتیبانی از کنترل‌های دقیق CPU و GPU.",
            "Popular enthusiast kernel for modern Google Pixel devices.",
            "https://xdaforums.com/search/?q=Kirisakura+Kernel", "Kirisakura kernel"),
        CustomKernelCatalogItem("ngk", "NoGravity Kernel (NGK)", "Gaming / POCO", MaintenanceStatus.ACTIVE,
            "محبوب‌ترین کرنل گیمینگ برای POCO F1، X3 Pro، F3، F5 و بسیاری از گوشی‌های شیائومی.",
            "Top gaming/performance kernel beloved by POCO & Xiaomi users.",
            "https://github.com/Pierre2324/NGK_Kernel", "NoGravity Kernel NGK"),
        CustomKernelCatalogItem("stormbreaker", "StormBreaker / Predator", "Xiaomi / Snapdragon", MaintenanceStatus.COMMUNITY,
            "کرنل بهینه و خنک با فریم‌ریت بالا برای سری Redmi Note و POCO.",
            "Well-known tuned kernel for Redmi Note & POCO Snapdragon devices.",
            "https://github.com/search?q=StormBreaker+kernel&type=repositories", "StormBreaker kernel"),
        CustomKernelCatalogItem("arter97", "arter97 Kernel", "OnePlus / Samsung / Xiaomi", MaintenanceStatus.COMMUNITY,
            "تمرکز روی بهینه‌سازی سطح پایین کامپایلر و سرعت حافظه (F2FS / IO).",
            "Low-level compiler-tuned kernel with strong I/O and memory speed.",
            "https://arter97.com/", "arter97 kernel"),
        CustomKernelCatalogItem("protonkernel", "Proton Kernel", "Minimal / Pixel", MaintenanceStatus.COMMUNITY,
            "سبک و ساده برای بهترین عملکرد واقعی بدون تغییرات خطرناک.",
            "Minimal kernel focused on real-world smoothness & efficiency.",
            "https://github.com/kdrag0n", "Proton Kernel"),
        CustomKernelCatalogItem("agni", "AGNi Kernel", "Xiaomi / Redmi / Legacy", MaintenanceStatus.ACTIVE,
            "پشتیبانی بی‌نظیر از گوشی‌های Redmi Note 4/5/7/8/10 و POCO با امکانات بسیار زیاد.",
            "Feature-rich kernel with long-term support across many Xiaomi models.",
            "https://github.com/psndna88", "AGNi kernel", supportsKernelSuNote = true),
        CustomKernelCatalogItem("quicksilver", "QuicksilveR Kernel", "Redmi / POCO", MaintenanceStatus.COMMUNITY,
            "ساخته‌شده برای سرعت پایدار، دمای پایین و سازگاری با رام‌های AOSP.",
            "Balanced AOSP kernel for Redmi Note & POCO devices.",
            "https://github.com/search?q=QuicksilveR+kernel&type=repositories", "QuicksilveR kernel"),
        CustomKernelCatalogItem("silvercore", "SilverCore Kernel", "Gaming / Xiaomi", MaintenanceStatus.COMMUNITY,
            "کرنل محبوب برای گوشی‌های قدیمی و میان‌رده شیائومی (POCO F1 / Note 8 و...).",
            "Popular community kernel focused on gaming & low thermals.",
            "https://github.com/search?q=SilverCore+kernel&type=repositories", "SilverCore kernel"),
        CustomKernelCatalogItem("radioactive", "Radioactive Kernel", "OnePlus / Pixel", MaintenanceStatus.COMMUNITY,
            "پایدار و روان با پشتیبانی از تنظیمات انرژی و عملکرد.",
            "Solid custom kernel widely used on OnePlus & Pixel lines.",
            "https://xdaforums.com/search/?q=Radioactive+kernel", "Radioactive kernel"),
        CustomKernelCatalogItem("cleanslate", "CleanSlate Kernel", "Pixel / HTC / Flagship", MaintenanceStatus.COMMUNITY,
            "اضافه کردن قابلیت‌های هوشمند (مثل ژست‌های صفحه و کنترل نور) با ثبات عالی.",
            "Adds handy gesture & display features while staying close to stock.",
            "https://xdaforums.com/search/?q=CleanSlate+kernel", "CleanSlate kernel"),
        CustomKernelCatalogItem("melt", "Melt / RealKing / N0kernel", "Xiaomi / AOSP", MaintenanceStatus.ACTIVE,
            "کرنل‌های مدرن جامعه شیائومی/پوکو با نسخه‌های دارای KernelSU داخلی.",
            "Modern Xiaomi/POCO kernels frequently shipped with KernelSU variants.",
            "https://github.com/search?q=RealKing+OR+N0kernel+kernel&type=repositories", "RealKing N0kernel kernel", supportsKernelSuNote = true),
        CustomKernelCatalogItem("baikal", "Immensity / F1xy / Vantom / Illusion", "Community Ports", MaintenanceStatus.COMMUNITY,
            "خانواده کرنل‌های معروف XDA برای اسنپدراگون‌های سری ۶۰۰/۷۰۰/۸۰۰.",
            "Well-known XDA kernel projects covering wide Snapdragon devices.",
            "https://xdaforums.com/search/?q=Immensity+OR+Vantom+OR+F1xy+kernel", "Immensity Vantom F1xy kernel"),
        CustomKernelCatalogItem("gki_official", "Google GKI (Generic Kernel Image)", "Android 12–15", MaintenanceStatus.ACTIVE,
            "ایمیج کرنل رسمی اندروید ۱۲ به بالا (5.10 / 5.15 / 6.1 / 6.6) برای دستگاه‌های مدرن GKI.",
            "Official Google Generic Kernel Image builds for GKI 2.0 Android devices.",
            "https://source.android.com/docs/core/architecture/kernel/generic-kernel-image", "GKI boot.img", supportsKernelSuNote = true)
    )

    // -------------------------------------------------------------------------
    // 3. Kali NetHunter + Linux Mobile & Rare/Obscure Alternative OSes
    // -------------------------------------------------------------------------
    val ALTERNATIVE_MOBILE_OS: List<AltMobileOsItem> = listOf(
        AltMobileOsItem(
            id = "kali_nethunter",
            name = "Kali NetHunter (Full / Lite / Rootless)",
            categoryLabelFa = "امنیت شبکه و تست نفوذ · ویژه ⭐",
            categoryLabelEn = "Security / Pentest · Featured ⭐",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "نسخه موبایل سیستم‌عامل Kali Linux دارای ۳ مدل: ۱) Full (نیازمند روت + کرنل NetHunter برای مانیتور مود Wi-Fi و USB HID)، ۲) Lite (فقط روت بدون کرنل اختصاصی)، ۳) Rootless (بدون روت داخل Termux روی هر گوشی!).",
            summaryEn = "Official mobile Kali Linux suite in 3 editions: Full (Root + NetHunter kernel for Wi-Fi monitor/HID), Lite (Root, stock kernel), and Rootless (no root via Termux).",
            compatibilityFa = "Rootless: تمام گوشی‌های اندروید · Full/Lite: مدل‌های پشتیبانی‌شده و پورت‌های XDA/GitLab",
            compatibilityEn = "Rootless: all Android phones · Full/Lite: official list + community ports",
            officialUrl = "https://www.kali.org/get-kali/#kali-mobile",
            searchKeyword = "Kali NetHunter",
            isFeatured = true
        ),
        AltMobileOsItem(
            id = "kali_nethunter_pro",
            name = "Kali NetHunter Pro (Native Linux)",
            categoryLabelFa = "لینوکس واقعی موبایل · ویژه ⭐",
            categoryLabelEn = "Native Mobile Linux · Featured ⭐",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "برخلاف نسخه اندروید، NetHunter Pro یک سیستم‌عامل لینوکس کامل (بر پایه Debian و رابط Phosh) است که بدون اندروید روی گوشی نصب می‌شود!",
            summaryEn = "True native Kali Linux mobile OS (Debian + Phosh) booting directly instead of Android.",
            compatibilityFa = "PinePhone، PinePhone Pro، OnePlus 6/6T، POCO F1 و پورت‌های آزمایشی جامعه",
            compatibilityEn = "PinePhone/Pro, OnePlus 6/6T, POCO F1 & experimental community ports",
            officialUrl = "https://www.kali.org/docs/nethunter/nethunter-pro/",
            searchKeyword = "Kali NetHunter Pro",
            isFeatured = true
        ),
        AltMobileOsItem(
            id = "ubuntu_touch",
            name = "Ubuntu Touch (UBports)",
            categoryLabelFa = "لینوکس موبایل",
            categoryLabelEn = "Mobile Linux",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "سیستم‌عامل متن‌باز بر پایه اوبونتو با رابط Lomiri، مصرف باتری عالی و بدون وابستگی به گوگل یا اپل.",
            summaryEn = "Ubuntu-based mobile OS with the Lomiri interface and UBports installer.",
            compatibilityFa = "ده‌ها گوشی مانند Pixel 3a، Fairphone، OnePlus، Xiaomi، Sony Xperia و Volla",
            compatibilityEn = "Pixel 3a, Fairphone, OnePlus, Xiaomi, Sony Xperia, Volla & more",
            officialUrl = "https://devices.ubuntu-touch.io/",
            searchKeyword = "Ubuntu Touch UBports"
        ),
        AltMobileOsItem(
            id = "postmarketos",
            name = "postmarketOS (pmOS)",
            categoryLabelFa = "لینوکس واقعی (Alpine)",
            categoryLabelEn = "True Linux (Alpine)",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "پروژه‌ای خارق‌العاده برای آوردن لینوکس واقعی Alpine روی صدها گوشی قدیمی و جدید با پشتیبانی ۱۰ ساله!",
            summaryEn = "Alpine Linux-based OS bringing mainline Linux and 10-year life to hundreds of phones.",
            compatibilityFa = "بیش از ۲۰۰ مدل گوشی/تبلت قدیمی و جدید (پشتیبانی Plasma Mobile، Phosh، Sxmo و Sway)",
            compatibilityEn = "200+ devices with Plasma Mobile, Phosh, Sxmo, XFCE or Sway UI",
            officialUrl = "https://wiki.postmarketos.org/wiki/Devices",
            searchKeyword = "postmarketOS"
        ),
        AltMobileOsItem(
            id = "droidian",
            name = "Droidian",
            categoryLabelFa = "لینوکس دبیان روی گوشی",
            categoryLabelEn = "Debian Mobile Linux",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "آوردن Debian GNU/Linux روی گوشی‌های اندرویدی با کمک Halium و رابط Phosh.",
            summaryEn = "Debian-based mobile Linux using Halium/libhybris for Android hardware.",
            compatibilityFa = "Pixel 3a، OnePlus 6، POCO F1، F(x)tec، Xiaomi و پورت‌های انجمن",
            compatibilityEn = "Broad Halium-ported Android phones & community builds",
            officialUrl = "https://droidian.org/",
            searchKeyword = "Droidian Linux"
        ),
        AltMobileOsItem(
            id = "mobian",
            name = "Mobian",
            categoryLabelFa = "لینوکس دبیان خالص",
            categoryLabelEn = "Mainline Debian",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "دبیان خالص و آزاد برای گوشی‌ها و تبلت‌های ARM بدون وابستگی به باینری‌های اندروید.",
            summaryEn = "Pure mainline Debian for mobile devices with Phosh/Plasma UI.",
            compatibilityFa = "PinePhone، Librem 5، OnePlus 6/6T، POCO F1 و Pixel 3a",
            compatibilityEn = "PinePhone, Librem 5, OnePlus 6/6T, POCO F1, Pixel 3a",
            officialUrl = "https://mobian-project.org/",
            searchKeyword = "Mobian"
        ),
        AltMobileOsItem(
            id = "sailfish",
            name = "Sailfish OS",
            categoryLabelFa = "سیستم‌عامل مستقل",
            categoryLabelEn = "Independent OS",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "سیستم‌عامل اروپایی بسیار روان با ژست‌های حرکتی (ادامه راه MeeGo نوکیا) و پورت‌های رایگان جامعه.",
            summaryEn = "Smooth gesture-driven European mobile OS descended from MeeGo.",
            compatibilityFa = "رسمی روی Sony Xperia و Jolla · غیررسمی روی ده‌ها گوشی اندرویدی",
            compatibilityEn = "Official on Sony Xperia & Jolla; unofficial ports for many phones",
            officialUrl = "https://wiki.merproject.org/wiki/Adaptations/libhybris",
            searchKeyword = "Sailfish OS port"
        ),
        AltMobileOsItem(
            id = "plasma_mobile",
            name = "KDE Plasma Mobile",
            categoryLabelFa = "رابط و محیط لینوکس",
            categoryLabelEn = "Linux Mobile Shell",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "نسخه موبایل دسکتاپ معروف KDE Plasma (قابل نصب روی postmarketOS، Manjaro ARM و Fedora).",
            summaryEn = "KDE's open-source mobile shell running on postmarketOS, Manjaro ARM & others.",
            compatibilityFa = "دستگاه‌های دارای کرنل Mainline و پورت‌های pmOS/Manjaro",
            compatibilityEn = "Devices supported by postmarketOS / Manjaro ARM / Fedora",
            officialUrl = "https://plasma-mobile.org/",
            searchKeyword = "Plasma Mobile"
        ),
        AltMobileOsItem(
            id = "woa_renegade",
            name = "Windows 10/11 on ARM (Renegade Project)",
            categoryLabelFa = "ویندوز روی گوشی! · نادر ⭐",
            categoryLabelEn = "Windows on Phone · Rare ⭐",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "نصب واقعی ویندوز ۱۰ یا ۱۱ نسخه ARM64 (با دسکتاپ کامل!) روی گوشی‌های اسنپدراگون با بوت‌لودر UEFI.",
            summaryEn = "Run real desktop Windows 10/11 ARM64 on Snapdragon phones via EDK2 UEFI.",
            compatibilityFa = "POCO F1، OnePlus 6/6T/7، Xiaomi Mi 8/9/Pad 5، Lumia 950 و Surface Duo",
            compatibilityEn = "POCO F1, OnePlus 6/7, Xiaomi Mi 8/9/Pad 5, Lumia 950, Surface Duo",
            officialUrl = "https://renegade-project.tech/",
            searchKeyword = "Renegade Project Windows ARM UEFI",
            isFeatured = true
        ),
        AltMobileOsItem(
            id = "arch_manjaro_arm",
            name = "Arch Linux ARM / DanctNIX / Manjaro ARM",
            categoryLabelFa = "لینوکس پیشرفته",
            categoryLabelEn = "Power Linux",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "توزیع‌های محبوب دسکتاپ (Arch و Manjaro) با مخزن کامل بسته‌ها برای گوشی‌های لینوکسی.",
            summaryEn = "Rolling-release Arch/Manjaro ARM images adapted for mobile hardware.",
            compatibilityFa = "PinePhone/Pro، برخی گوشی‌های OnePlus و POCO",
            compatibilityEn = "PinePhone/Pro & selected mainline Qualcomm phones",
            officialUrl = "https://github.com/dreemurrs-embedded/Pine64-Arch",
            searchKeyword = "Arch Linux ARM OR Manjaro ARM phone"
        ),
        AltMobileOsItem(
            id = "fedora_mobility",
            name = "Fedora Mobility",
            categoryLabelFa = "لینوکس موبایل",
            categoryLabelEn = "Mobile Linux",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "تلاش رسمی جامعه Fedora برای اجرای لینوکس مدرن و امن روی گوشی‌ها و تبلت‌های ARM.",
            summaryEn = "Community Fedora spins tailored for ARM smartphones & tablets.",
            compatibilityFa = "PinePhone، OnePlus 6، دستگاه‌های آزمایشی Phosh",
            compatibilityEn = "PinePhone & experimental mainline phones",
            officialUrl = "https://fedoraproject.org/wiki/SIGs/Mobility",
            searchKeyword = "Fedora Mobility"
        ),
        AltMobileOsItem(
            id = "pureos",
            name = "PureOS Mobile",
            categoryLabelFa = "لینوکس حریم‌خصوصی",
            categoryLabelEn = "Privacy Linux",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "سیستم‌عامل تاییدشده توسط FSF، کاملاً آزاد و بدون باینری غیرآزاد (اصالتاً برای Librem 5).",
            summaryEn = "FSF-endorsed fully free Debian derivative originally built for Librem 5.",
            compatibilityFa = "Librem 5 و برخی پورت‌های غیررسمی Phosh",
            compatibilityEn = "Librem 5 & community Phosh ports",
            officialUrl = "https://pureos.net/",
            searchKeyword = "PureOS mobile"
        ),
        AltMobileOsItem(
            id = "sxmo",
            name = "Sxmo (Simple X Mobile)",
            categoryLabelFa = "لینوکس مینیمال / هکری",
            categoryLabelEn = "Minimalist Linux",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "محیط موبایل بسیار سبک، کیبوردی و قابل اسکریپت‌نویسی (بر پایه postmarketOS/Alpine) مناسب خوره‌های لینوکس.",
            summaryEn = "Ultra-light scriptable tiling/menu mobile environment for power users.",
            compatibilityFa = "تمام گوشی‌های پشتیبانی‌شده توسط postmarketOS",
            compatibilityEn = "Devices supported by postmarketOS",
            officialUrl = "https://sxmo.org/",
            searchKeyword = "Sxmo mobile"
        ),
        AltMobileOsItem(
            id = "maemo_leste",
            name = "Maemo Leste",
            categoryLabelFa = "سیستم‌عامل نادر / کلاسیک",
            categoryLabelEn = "Rare / Classic OS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "احیای سیستم‌عامل افسانه‌ای نوکیا N900 بر پایه Debian/Devuan بدون systemd.",
            summaryEn = "Revival of Nokia N900's Maemo on modern Debian/Devuan.",
            compatibilityFa = "Nokia N900، Motorola Droid 4، PinePhone و گوشی‌های خاص",
            compatibilityEn = "Nokia N900, Droid 4, PinePhone & select devices",
            officialUrl = "https://maemo-leste.github.io/",
            searchKeyword = "Maemo Leste"
        ),
        AltMobileOsItem(
            id = "nemo_mobile",
            name = "Nemo Mobile",
            categoryLabelFa = "سیستم‌عامل نادر",
            categoryLabelEn = "Rare Linux OS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "پروژه کاملاً متن‌باز هم‌خانواده MeeGo و Sailfish با رابط کاربری Glacier.",
            summaryEn = "Open-source MeeGo/Mer continuation featuring the Glacier UI.",
            compatibilityFa = "PinePhone و گوشی‌های پشتیبانی‌شده با libhybris",
            compatibilityEn = "PinePhone & experimental libhybris ports",
            officialUrl = "https://nemomobile.net/",
            searchKeyword = "Nemo Mobile"
        ),
        AltMobileOsItem(
            id = "kupfer",
            name = "Kupfer (Arch Linux Mobile)",
            categoryLabelFa = "لینوکس آزمایشی / نادر",
            categoryLabelEn = "Rare Linux OS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "پورت موبایل بر پایه Arch Linux با تمرکز روی گوشی‌های اسنپدراگون (مثل OnePlus 6 و POCO F1).",
            summaryEn = "Arch Linux-based mobile distro targeting mainline Snapdragon phones.",
            compatibilityFa = "OnePlus 6/6T، POCO F1 و گوشی‌های آزمایشی",
            compatibilityEn = "OnePlus 6/6T, POCO F1 & community targets",
            officialUrl = "https://kupfer.gitlab.io/",
            searchKeyword = "Kupfer Linux mobile"
        ),
        AltMobileOsItem(
            id = "mobile_nixos",
            name = "NixOS Mobile (mobile-nixos)",
            categoryLabelFa = "لینوکس خاص (Nix)",
            categoryLabelEn = "Rare Linux OS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "اجرای سیستم‌عامل خاص و بازتولیدپذیر NixOS روی گوشی‌های هوشمند پشتیبانی‌شده.",
            summaryEn = "Experimental port of declarative NixOS to mobile devices.",
            compatibilityFa = "OnePlus 6، PinePhone، POCO F1، Pixel 3a و چند مدل خاص",
            compatibilityEn = "OnePlus 6, PinePhone, POCO F1, Pixel 3a",
            officialUrl = "https://mobile.nixos.org/",
            searchKeyword = "mobile-nixos"
        ),
        AltMobileOsItem(
            id = "replicant",
            name = "Replicant (100% FOSS)",
            categoryLabelFa = "آزادی مطلق / نادر",
            categoryLabelEn = "100% Free Software",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "نسخه کاملاً آزاد اندروید بدون حتی یک درایور غیرآزاد؛ مخصوص کاربران متعهد به نرم‌افزار آزاد.",
            summaryEn = "Fully free software Android distribution replacing proprietary blobs.",
            compatibilityFa = "مدل‌های کلاسیک Galaxy S2/S3/Note 2 و چند دستگاه دیگر",
            compatibilityEn = "Classic Samsung Galaxy S2/S3/Note 2 & select legacy devices",
            officialUrl = "https://replicant.us/",
            searchKeyword = "Replicant OS"
        ),
        AltMobileOsItem(
            id = "capyloon",
            name = "Capyloon / B2G (Boot to Gecko)",
            categoryLabelFa = "مبتنی بر وب / نادر",
            categoryLabelEn = "Rare Web OS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "نسل جدید سیستم‌عامل Firefox OS / KaiOS با تمرکز بر حریم خصوصی و وب‌اپ‌ها.",
            summaryEn = "Privacy-centric successor to Firefox OS / Boot to Gecko.",
            compatibilityFa = "PinePhone، Librem 5 و برخی پورت‌های اندروید",
            compatibilityEn = "PinePhone, Librem 5 & experimental builds",
            officialUrl = "https://capyloon.org/",
            searchKeyword = "Capyloon B2G mobile"
        ),
        AltMobileOsItem(
            id = "luneos",
            name = "LuneOS (ادامه webOS)",
            categoryLabelFa = "سیستم‌عامل نادر",
            categoryLabelEn = "Rare OS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "پروژه متن‌باز ادامه‌دهنده Palm/HP webOS با رابط کارتی منحصربه‌فرد.",
            summaryEn = "Open-source continuation of Palm/HP webOS for phones & tablets.",
            compatibilityFa = "PinePhone، Nexus، Xiaomi و پورت‌های قدیمی",
            compatibilityEn = "PinePhone & legacy Android ports",
            officialUrl = "https://webos-ports.org/",
            searchKeyword = "LuneOS webOS"
        ),
        AltMobileOsItem(
            id = "openharmony",
            name = "OpenHarmony",
            categoryLabelFa = "سیستم‌عامل جایگزین",
            categoryLabelEn = "Alternative OS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "هسته متن‌باز سیستم‌عامل مستقل Huawei HarmonyOS برای بردها و دستگاه‌های موبایل.",
            summaryEn = "Open-source foundation of HarmonyOS for mobile & embedded hardware.",
            compatibilityFa = "بردهای توسعه و دستگاه‌های آزمایشی",
            compatibilityEn = "Dev boards & experimental hardware ports",
            officialUrl = "https://www.openharmony.cn/",
            searchKeyword = "OpenHarmony phone port"
        ),
        AltMobileOsItem(
            id = "asteroidos",
            name = "AsteroidOS (ساعت هوشمند)",
            categoryLabelFa = "ساعت هوشمند (لینوکس)",
            categoryLabelEn = "Smartwatch Linux",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "سیستم‌عامل آزاد لینوکسی برای ساعت‌های هوشمند قدیمی Wear OS!",
            summaryEn = "Open-source Linux replacement OS for Wear OS smartwatches.",
            compatibilityFa = "انواع ساعت‌های هوشمند ASUS، LG، Sony، Huawei، Moto و Fossil",
            compatibilityEn = "Various Wear OS watches from LG, Sony, Huawei, Moto, Fossil",
            officialUrl = "https://asteroidos.org/",
            searchKeyword = "AsteroidOS"
        ),
        AltMobileOsItem(
            id = "blissos_x86",
            name = "Bliss OS / Android-x86",
            categoryLabelFa = "تبلت و x86",
            categoryLabelEn = "x86 / Tablet OS",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "اجرای اندروید مدرن روی تبلت‌های ویندوزی، لپ‌تاپ‌ها و دستگاه‌های x86/64.",
            summaryEn = "Android ports for x86/64 tablets, convertibles & PCs.",
            compatibilityFa = "تبلت‌ها و دستگاه‌های x86 / Surface / PC",
            compatibilityEn = "x86/64 tablets, 2-in-1s & PCs",
            officialUrl = "https://blissos.org/",
            searchKeyword = "Bliss OS Android-x86"
        )
    )

    // -------------------------------------------------------------------------
    // 4. Complete Root Methods & Files Catalog (Modern + Legacy SuperSU + Security Warnings)
    // -------------------------------------------------------------------------
    val ROOT_METHODS_CATALOG: List<RootMethodCatalogItem> = listOf(
        RootMethodCatalogItem(
            id = "magisk",
            name = "Magisk (Stable / Canary / Alpha)",
            androidRange = "Android 6.0 – 15+",
            status = MaintenanceStatus.ACTIVE,
            isOpenSource = true,
            isLegacyOrWarning = false,
            summaryFa = "استاندارد اصلی و محبوب‌ترین ابزار روت بدون دستکاری پارتیشن سیستم (Systemless) با پچ کردن boot.img یا init_boot.img و پشتیبانی از ماژول‌ها و Zygisk.",
            summaryEn = "Industry-standard systemless root via patching boot.img / init_boot.img with rich module & Zygisk ecosystem.",
            officialUrl = "https://github.com/topjohnwu/Magisk/releases",
            searchKeyword = "Magisk APK"
        ),
        RootMethodCatalogItem(
            id = "kitsune_mask",
            name = "Kitsune Mask (Magisk Delta)",
            androidRange = "Android 6.0 – 15",
            status = MaintenanceStatus.COMMUNITY,
            isOpenSource = true,
            isLegacyOrWarning = false,
            summaryFa = "شاخه محبوب جامعه از Magisk دارای MagiskHide کلاسیک و SuList برای پنهان‌سازی راحت‌تر روت.",
            summaryEn = "Community Magisk fork re-introducing classic MagiskHide & SuList controls.",
            officialUrl = "https://github.com/HuskyDG/magisk-files/releases",
            searchKeyword = "Kitsune Mask Magisk Delta"
        ),
        RootMethodCatalogItem(
            id = "kernelsu",
            name = "KernelSU (رسمی)",
            androidRange = "Android 11–15+ (GKI / Non-GKI)",
            status = MaintenanceStatus.ACTIVE,
            isOpenSource = true,
            isLegacyOrWarning = false,
            summaryFa = "روت فوق‌العاده قوی در سطح هسته لینوکس (Kernel Space)! بسیار مخفی‌تر از روش‌های قدیمی و ایده‌آل برای گوشی‌های دارای کرنل GKI 5.10 به بالا (یا کرنل کامپایل‌شده اختصاصی).",
            summaryEn = "Kernel-space root working inside Linux kernel; cleaner hiding & ideal for GKI 5.10+ or patched custom kernels.",
            officialUrl = "https://github.com/tiann/KernelSU/releases",
            searchKeyword = "KernelSU"
        ),
        RootMethodCatalogItem(
            id = "kernelsu_next",
            name = "KernelSU Next / SukiSU Ultra",
            androidRange = "Android 8 – 15+ (Kernel 4.14–6.6+)",
            status = MaintenanceStatus.ACTIVE,
            isOpenSource = true,
            isLegacyOrWarning = false,
            summaryFa = "فورک‌های بسیار فعال و پیشرفته KernelSU با پشتیبانی بهتر از کرنل‌های قدیمی‌تر (غیر GKI)، Mountify و سازگاری با SUSFS.",
            summaryEn = "Active KernelSU forks extending support to older non-GKI kernels, Magic Mount & SUSFS.",
            officialUrl = "https://github.com/KernelSU-Next/KernelSU-Next/releases",
            searchKeyword = "KernelSU Next OR SukiSU Ultra"
        ),
        RootMethodCatalogItem(
            id = "apatch",
            name = "APatch (KernelPatch)",
            androidRange = "ARM64 · Kernel 3.18 – 6.6+",
            status = MaintenanceStatus.ACTIVE,
            isOpenSource = true,
            isLegacyOrWarning = false,
            summaryFa = "روت جدید و فوق‌العاده هوشمند بر پایه پچ مستقیم باینری کرنل داخل boot.img (شبیه سادگی Magisk ولی با قدرت KernelSU!). روی بسیاری از گوشی‌های قدیمی ARM64 با کرنل 3.18 به بالا هم جواب می‌دهد.",
            summaryEn = "Kernel-level root patched directly into boot.img (Magisk-like ease + KernelSU power) for ARM64 kernels 3.18–6.6+.",
            officialUrl = "https://github.com/bmax121/APatch/releases",
            searchKeyword = "APatch KernelPatch"
        ),
        RootMethodCatalogItem(
            id = "supersu",
            name = "SuperSU (Chainfire — مخصوص گوشی‌های قدیمی)",
            androidRange = "Android 2.3 – 8.0 (Legacy)",
            status = MaintenanceStatus.LEGACY,
            isOpenSource = false,
            isLegacyOrWarning = true,
            summaryFa = "ابزار کلاسیک روت برای گوشی‌های بسیار قدیمی (اندروید ۲.۳ تا ۷ و ۸ — مثل Galaxy S2/S3/S4/Note2) که Magisk یا KernelSU رویشان نصب نمی‌شود. معمولاً به صورت فایل Flashable ZIP (مثل v2.82 SR5) از طریق ریکاوری TWRP/CWM فلش می‌شود.",
            summaryEn = "Classic legacy root ZIP (v2.82 SR5) strictly for vintage Android 2.3–8.0 phones unable to run Magisk or KernelSU.",
            warningFa = "هشدار مهم: توسعه SuperSU از سال ۲۰۱۸ متوقف شده و متن‌باز نیست! روی اندروید ۹ به بالا به هیچ وجه استفاده نکنید (باعث بوت‌لوپ می‌شود). همچنین مواظب سایت‌های جعلی و آلوده به بدافزار باشید و فقط نسخه آرشیوشده Chainfire (v2.82 SR5) را با بررسی SHA-256 بگیرید.",
            warningEn = "Warning: Discontinued since 2018 & closed-source! Never flash on Android 9+ (bootloop risk). Watch out for fake clone sites; use only verified archived v2.82 SR5.",
            officialUrl = "https://xdaforums.com/c/supersu.11975/",
            searchKeyword = "SuperSU v2.82 SR5 zip XDA"
        ),
        RootMethodCatalogItem(
            id = "cf_autoroot",
            name = "CF-Auto-Root (سامسونگ قدیمی)",
            androidRange = "Android 2.3 – 7.1 (Samsung Odin)",
            status = MaintenanceStatus.LEGACY,
            isOpenSource = false,
            isLegacyOrWarning = true,
            summaryFa = "پکیج قدیمی Chainfire برای روت سریع گوشی‌های قدیمی سامسونگ (مثل S3/S4/S5/Note2/J1-J7) از طریق اسلات AP در Download Mode / Odin.",
            summaryEn = "Legacy Chainfire Odin AP packages for vintage Samsung Galaxy phones (Android 2.3–7.1).",
            warningFa = "فقط برای مدل‌های قدیمی با دقیقاً همان شماره مدل (SM-xxxx / GT-xxxx) استفاده شود؛ روی گوشی‌های جدید اندروید ۸+ استفاده نشود.",
            warningEn = "Strictly for exact matching vintage Samsung model numbers; do not use on modern Android 8+ devices.",
            officialUrl = "https://xdaforums.com/search/?q=CF-Auto-Root",
            searchKeyword = "CF-Auto-Root"
        ),
        RootMethodCatalogItem(
            id = "lineage_su",
            name = "LineageOS SU Addon (Legacy)",
            androidRange = "Android 7.1 – 9.0 (LineageOS 14.1–16.0)",
            status = MaintenanceStatus.LEGACY,
            isOpenSource = true,
            isLegacyOrWarning = false,
            summaryFa = "فایل ZIP رسمی و قدیمی تیم LineageOS برای اضافه کردن دسترسی روت به رام‌های LineageOS 14.1 تا 16.0 (در نسخه‌های جدیدتر حذف شد و جای خود را به Magisk داد).",
            summaryEn = "Archived official LineageOS root ZIP addon for LineageOS 14.1–16.0 (replaced by Magisk in newer releases).",
            officialUrl = "https://download.lineageos.org/extras",
            searchKeyword = "LineageOS addonsu zip"
        ),
        RootMethodCatalogItem(
            id = "legacy_oneclick_warning",
            name = "KingRoot / KingoRoot / Towelroot / Framaroot",
            androidRange = "Android 2.x – 5.1 (فقط اطلاعاتی)",
            status = MaintenanceStatus.AVOID_WARNING,
            isOpenSource = false,
            isLegacyOrWarning = true,
            summaryFa = "ابزارهای یک‌کلیک قدیمی دهه گذشته که با حفره‌های امنیتی قدیمی روت می‌کردند. صرفاً جهت اطلاع کاربران گوشی‌های خیلی قدیمی لیست شده‌اند.",
            summaryEn = "Deprecated closed-source one-click exploit root tools from the Android 2–5 era (listed for reference only).",
            warningFa = "توصیه نمی‌شود — بدون لینک دانلود: این ابزارها متن‌باز نیستند، برخی حاوی تبلیغ‌افزار/بدافزار هستند و برای گوشی‌های جدید اصلاً کار نمی‌کنند. همیشه از Magisk، KernelSU یا APatch (یا برای گوشی‌های خیلی قدیمی، TWRP + SuperSU آرشیوی مطمئن) استفاده کنید.",
            warningEn = "NOT recommended (no download link provided): closed-source, known adware/privacy concerns, and non-functional on modern Android. Prefer Magisk, KernelSU, or APatch.",
            officialUrl = "",
            searchKeyword = "Towelroot KingRoot warning",
            hasDownloadableLink = false
        )
    )

    // -------------------------------------------------------------------------
    // 5. Online Patch Finder Categories (Search across internet with warnings)
    // -------------------------------------------------------------------------
    val ONLINE_PATCH_CATEGORIES: List<OnlinePatchCategoryItem> = listOf(
        OnlinePatchCategoryItem("boot_initboot", "پچ بوت و روت (boot / init_boot)", "Boot / Init_boot Root Patch",
            "یافتن فایل‌های boot.img، init_boot.img و رام اصلی هم‌نسخه برای پچ با Magisk / KernelSU / APatch.",
            "Find matching stock boot/init_boot images and root patching guides.",
            "https://github.com/topjohnwu/Magisk/releases", "stock boot.img OR init_boot.img", 0xFF10B981),
        OnlinePatchCategoryItem("vbmeta_dfe", "پچ vbmeta / dm-verity / DFE", "vbmeta, dm-verity & ForceEncrypt",
            "جستجوی فایل‌های vbmeta خالی و پکیج Disable_Dm-Verity_ForceEncrypt (DFE) برای جلوگیری از بوت‌لوپ بعد از روت/ریکاوری.",
            "Disable AVB verification & force-encryption ZIPs and vbmeta images.",
            "https://xdaforums.com/search/?q=Disable_Dm-Verity_ForceEncrypt", "Disable_Dm-Verity_ForceEncrypt OR vbmeta", 0xFF06B6D4),
        OnlinePatchCategoryItem("zygisk_shamiko", "Zygisk Next / ReZygisk / Shamiko", "Zygisk & Root Hiding Modules",
            "ماژول‌های ضروری برای فعال‌سازی Zygisk روی KernelSU/APatch و پنهان‌سازی روت.",
            "Open-source Zygisk implementations and hiding companion modules.",
            "https://github.com/Dr-TSNG/ZygiskNext/releases", "ZygiskNext OR ReZygisk OR Shamiko", 0xFF3B82F6),
        OnlinePatchCategoryItem("play_integrity", "Play Integrity Fix / Tricky Store", "Play Integrity & Attestation",
            "ماژول‌های رفع خطای Play Integrity برای اجرای اپلیکیشن‌های حساس پس از روت.",
            "Popular community modules for device integrity checks after rooting.",
            "https://github.com/chiteroman/PlayIntegrityFix/releases", "PlayIntegrityFix OR TrickyStore", 0xFF8B5CF6),
        OnlinePatchCategoryItem("lsposed_busybox", "LSPosed (JingMatrix) و BusyBox", "LSPosed Framework & BusyBox",
            "فریم‌ورک مدرن Xposed (فورک‌های فعال برای اندروید ۱۴/۱۵) و ابزار خط فرمان BusyBox NDK.",
            "Active LSPosed forks (Android 8–15+) and BusyBox NDK module.",
            "https://github.com/JingMatrix/LSPosed/releases", "LSPosed JingMatrix OR BusyBox NDK", 0xFFEC4899),
        OnlinePatchCategoryItem("gapps_microg", "GApps و microG", "GApps & microG Packages",
            "پکیج‌های سرویس گوگل (NikGApps، MindTheGapps، BiTGApps، FlameGApps) و جایگزین آزاد microG.",
            "Google Apps packages & open-source microG replacements for AOSP ROMs.",
            "https://nikgapps.com/", "NikGApps OR MindTheGapps OR BiTGApps", 0xFF14B8A6),
        OnlinePatchCategoryItem("recoveries_online", "ریکاوری‌های کاستوم (همه منابع)", "Custom Recoveries (All Web)",
            "جستجوی TWRP، OrangeFox، PitchBlack (PBRP)، SHRP و Lineage Recovery (حتی نسخه‌های غیررسمی).",
            "Search official & unofficial TWRP, OrangeFox, PBRP, SHRP & Lineage Recovery.",
            "https://dl.twrp.me/", "TWRP OR OrangeFox OR PBRP recovery", 0xFFF59E0B),
        OnlinePatchCategoryItem("camera_audio_csc", "پچ دوربین، صدا، مودم، CSC و گیمینگ", "Camera, Audio, Modem, CSC & Thermal",
            "یافتن پچ‌های GCam / Leica، Dolby/ViPER4Android، آپدیت مودم/بیس‌بند و ماژول‌های ضبط تماس و حرارتی.",
            "GCam ports, ViPER4Android/Dolby, modem firmware & thermal/gaming tweaks.",
            "https://www.celsoazevedo.com/files/android/google-camera/", "GCam OR Dolby OR modem OR thermal patch", 0xFF6366F1),
        OnlinePatchCategoryItem("unbrick_edl_mtk", "آنبریک (EDL Firehose / MTK Scatter / DA)", "Unbrick / Firehose / Scatter",
            "جستجوی اطلاعاتی فایل‌های سرویس Qualcomm EDL Firehose، MediaTek Scatter/DA و PAC (با نهایت احتیاط!).",
            "Informational search for EDL Firehose, MTK Scatter/DA & unbrick packages.",
            "https://xdaforums.com/search/?q=unbrick+firehose+scatter", "unbrick firehose OR scatter", 0xFFEF4444)
    )

    // -------------------------------------------------------------------------
    // 6. Custom OEM UI / Brand Skin Finder (Custom One UI & Every Brand UI Port)
    // -------------------------------------------------------------------------
    val OEM_UI_BRAND_FILTERS: List<String> = listOf(
        "ALL",
        "Samsung",
        "Xiaomi",
        "OnePlus/OPPO/Realme",
        "Nothing",
        "Pixel",
        "Vivo/iQOO",
        "Motorola",
        "Huawei/Honor",
        "Sony/ASUS",
        "Transsion/ZTE/Meizu",
        "Universal GSI"
    )

    val CUSTOM_OEM_UIS: List<CustomOemUiItem> = listOf(
        // Samsung — Custom One UI
        CustomOemUiItem(
            id = "oneui_un1ca",
            name = "UN1CA (Custom One UI + Galaxy AI)",
            brandKey = "Samsung",
            uiFamily = "Samsung One UI 6.x / 7.x Mod",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "معروف‌ترین رام کاستوم One UI سامسونگ؛ سبک‌شده، بدون برنامه‌های اضافی و همراه با امکانات پرچم‌داران و Galaxy AI برای سری S و A.",
            summaryEn = "Leading open-source debloated Samsung One UI mod bringing flagship & Galaxy AI features to S and A series.",
            officialUrl = "https://github.com/salvo-giangrieco/UN1CA",
            searchKeyword = "UN1CA One UI ROM",
            accentHex = 0xFF3B82F6
        ),
        CustomOemUiItem(
            id = "oneui_extremerom",
            name = "ExtremeROM / NCX One UI",
            brandKey = "Samsung",
            uiFamily = "Samsung One UI Flagship Port",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "پورت‌های بسیار پرطرفدار One UI پرچم‌داران جدید سامسونگ برای گوشی‌های سری A، S و Note با بهینه‌سازی رم و باتری.",
            summaryEn = "Popular flagship One UI ports targeting Galaxy A, S & Note models with tuned smoothness.",
            officialUrl = "https://github.com/ExtremeXT",
            searchKeyword = "ExtremeROM OR NCX One UI port",
            accentHex = 0xFF3B82F6
        ),
        CustomOemUiItem(
            id = "oneui_noble",
            name = "Noble ROM (Legacy Galaxy One UI Port)",
            brandKey = "Samsung",
            uiFamily = "Samsung One UI Port",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "آوردن نسخه‌های جدیدتر One UI به پرچم‌داران قدیمی‌تر سامسونگ (مثل S9، S10، Note 9، Note 10).",
            summaryEn = "Brings modern Samsung One UI versions to older Galaxy S9/S10/Note9/Note10 flagships.",
            officialUrl = "https://xdaforums.com/search/?q=Noble+ROM+One+UI",
            searchKeyword = "Noble ROM One UI",
            accentHex = 0xFF3B82F6
        ),
        CustomOemUiItem(
            id = "oneui_drketan_beyond",
            name = "Dr.Ketan / BeyondROM (Tweaked One UI)",
            brandKey = "Samsung",
            uiFamily = "Samsung Stock-Base Custom",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "رام‌های سبک‌شده و تقویت‌شده بر پایه رام رسمی سامسونگ با امکانات حرفه‌ای، دیبلوت و تنظیمات اختصاصی.",
            summaryEn = "Refined stock-based Samsung One UI ROMs with debloating and power-user tweaks.",
            officialUrl = "https://xdaforums.com/search/?q=Dr.Ketan+OR+BeyondROM",
            searchKeyword = "Dr.Ketan OR BeyondROM One UI",
            accentHex = 0xFF3B82F6
        ),
        CustomOemUiItem(
            id = "oneui_port_generic",
            name = "Custom One UI Port Finder (هر مدل سامسونگ)",
            brandKey = "Samsung",
            uiFamily = "One UI 5 / 6 / 7 Ports",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "جستجوی اختصاصی پورت‌های غیررسمی One UI و One UI Core در XDA، گیت‌هاب و کانال‌های تلگرام بر اساس کدنام دقیق دستگاه.",
            summaryEn = "Targeted search for community One UI 5/6/7 ports across XDA, GitHub & Telegram channels.",
            officialUrl = "",
            searchKeyword = "One UI port ROM",
            accentHex = 0xFF3B82F6
        ),

        // Xiaomi / Redmi / POCO — Custom HyperOS & MIUI
        CustomOemUiItem(
            id = "xiaomi_eu_hyperos",
            name = "Xiaomi.eu (Custom HyperOS / MIUI)",
            brandKey = "Xiaomi",
            uiFamily = "HyperOS / MIUI Stock Mod",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "محبوب‌ترین رابط کاستوم شیائومی بر پایه رام چین؛ بدون تبلیغات، با زبان کامل، دوربین پرچم‌دار و سرویس گوگل داخلی.",
            summaryEn = "Gold-standard China-base HyperOS/MIUI ROM — ad-free, debloated, multilingual, full camera & GApps.",
            officialUrl = "https://xiaomi.eu/community/",
            searchKeyword = "Xiaomi.eu HyperOS MIUI",
            accentHex = 0xFFF97316
        ),
        CustomOemUiItem(
            id = "xiaomi_elite_pulse_hellas",
            name = "EliteRom / Pulse / MIUI Hellas / MiTN",
            brandKey = "Xiaomi",
            uiFamily = "Custom HyperOS / MIUI Ports",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "مجموعه محبوب‌ترین مودهای جامعه برای HyperOS و MIUI با کنترل‌سنتر جدید، انیمیشن‌های روان و ویرایشگر پیشرفته.",
            summaryEn = "Community HyperOS & MIUI modded builds featuring enhanced UI controls, animations & battery tuning.",
            officialUrl = "https://xdaforums.com/search/?q=HyperOS+port+OR+EliteRom",
            searchKeyword = "HyperOS port OR EliteRom OR Pulse ROM",
            accentHex = 0xFFF97316
        ),
        CustomOemUiItem(
            id = "xiaomi_hyperos_port_other",
            name = "HyperOS / MIUI Port (پورت روی برندهای دیگر هم!)",
            brandKey = "Xiaomi",
            uiFamily = "Cross-Device HyperOS Port",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "جستجوی پورت‌های HyperOS روی گوشی‌های شیائومی قدیمی‌تر و حتی برخی گوشی‌های غیرشیائومی (وان‌پلاس، ریلمی، سامسونگ).",
            summaryEn = "Search cross-device HyperOS & MIUI ports for legacy Xiaomi phones and select other brands.",
            officialUrl = "",
            searchKeyword = "HyperOS port ROM",
            accentHex = 0xFFF97316
        ),

        // OnePlus / OPPO / Realme — OxygenOS / ColorOS / Realme UI
        CustomOemUiItem(
            id = "oos_coloros_port",
            name = "OxygenOS Port / Mod (OnePlus UI)",
            brandKey = "OnePlus/OPPO/Realme",
            uiFamily = "OxygenOS 13 / 14 / 15",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "پورت رابط سریع و روان OxygenOS وان‌پلاس برای مدل‌های دیگر OnePlus، شیائومی/پوکو و برخی گوشی‌های اسنپدراگون.",
            summaryEn = "Fast, clean OxygenOS ports adapted for other OnePlus, Xiaomi/POCO & Snapdragon devices.",
            officialUrl = "https://xdaforums.com/search/?q=OxygenOS+port+ROM",
            searchKeyword = "OxygenOS port ROM",
            accentHex = 0xFFEF4444
        ),
        CustomOemUiItem(
            id = "coloros_realmeui_port",
            name = "ColorOS & Realme UI Ports / Mods",
            brandKey = "OnePlus/OPPO/Realme",
            uiFamily = "ColorOS / Realme UI 5 & 6",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "جستجوی پورت‌های ColorOS اوپو و Realme UI با انیمیشن‌های فوق‌العاده نرم و امکانات دوربین روی دستگاه‌های سازگار.",
            summaryEn = "Smooth ColorOS and Realme UI community ports with flagship animations and extra features.",
            officialUrl = "https://xdaforums.com/search/?q=ColorOS+OR+RealmeUI+port+ROM",
            searchKeyword = "ColorOS OR Realme UI port ROM",
            accentHex = 0xFFEF4444
        ),

        // Nothing OS
        CustomOemUiItem(
            id = "nothingos_port",
            name = "Nothing OS Port (رابط خاص Nothing)",
            brandKey = "Nothing",
            uiFamily = "Nothing OS 2.x / 3.x Port",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "تجربه طراحی مینیمال و ماتریس نقطه‌ای Nothing OS روی گوشی‌های Nothing و پورت‌های آزمایشی جامعه برای سایر برندها.",
            summaryEn = "Minimal dot-matrix Nothing OS community ports for Nothing devices & experimental targets.",
            officialUrl = "https://xdaforums.com/search/?q=NothingOS+port+ROM",
            searchKeyword = "Nothing OS port ROM",
            accentHex = 0xFFE2E8F0
        ),

        // Google Pixel UI
        CustomOemUiItem(
            id = "pixelui_port",
            name = "PixelUI / Pixel Experience / PixelOS Mods",
            brandKey = "Pixel",
            uiFamily = "Google Pixel UI",
            status = MaintenanceStatus.ACTIVE,
            summaryFa = "آوردن رابط کاربری خالص و هوشمند Google Pixel (تم Monet، انیمیشن‌ها و امکانات انحصاری) روی تمام برندها.",
            summaryEn = "Pure Google Pixel UI experience & exclusive features ported across nearly all Android brands.",
            officialUrl = "https://pixelos.net/",
            searchKeyword = "PixelOS OR PixelUI port ROM",
            accentHex = 0xFF10B981
        ),

        // Vivo / iQOO — OriginOS & FuntouchOS
        CustomOemUiItem(
            id = "originos_funtouch_port",
            name = "OriginOS & FuntouchOS Ports (Vivo / iQOO)",
            brandKey = "Vivo/iQOO",
            uiFamily = "OriginOS 4/5 · FuntouchOS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "پورت‌های رابط پرانیمیشن OriginOS چین و FuntouchOS ویوو برای گوشی‌های سازگار جامعه.",
            summaryEn = "Fluid OriginOS & FuntouchOS community ports for supported Snapdragon/Dimensity models.",
            officialUrl = "https://xdaforums.com/search/?q=OriginOS+port+ROM",
            searchKeyword = "OriginOS OR FuntouchOS port ROM",
            accentHex = 0xFF6366F1
        ),

        // Motorola — MyUX / Hello UI
        CustomOemUiItem(
            id = "moto_myux_helloui",
            name = "Motorola MyUX & Hello UI Ports",
            brandKey = "Motorola",
            uiFamily = "MyUX / Hello UI",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "رابط کاربری بسیار نزدیک به اندروید خام موتورولا با ژست‌های حرکتی معروف (تکان دادن برای چراغ‌قوه و دوربین).",
            summaryEn = "Near-stock Motorola MyUX & Hello UI ports with signature Moto gestures.",
            officialUrl = "https://xdaforums.com/search/?q=Hello+UI+OR+MyUX+port",
            searchKeyword = "Hello UI OR MyUX port ROM",
            accentHex = 0xFF06B6D4
        ),

        // Huawei / Honor — EMUI & MagicOS
        CustomOemUiItem(
            id = "emui_magicos_mod",
            name = "EMUI / MagicOS Mods & Custom Ports",
            brandKey = "Huawei/Honor",
            uiFamily = "EMUI / MagicOS",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "جستجوی رام‌های سبک‌شده، تم‌ها و پورت‌های جامعه‌محور EMUI هواوی و MagicOS آنر (توجه: بیشتر مدل‌های جدید بوت‌لودر قفل دارند).",
            summaryEn = "Search community EMUI & MagicOS modded builds and themes (note: locked bootloaders limit modern devices).",
            officialUrl = "https://xdaforums.com/search/?q=MagicOS+OR+EMUI+port+ROM",
            searchKeyword = "EMUI OR MagicOS port ROM",
            accentHex = 0xFFEC4899
        ),

        // Sony / ASUS
        CustomOemUiItem(
            id = "xperia_rog_zenui",
            name = "Xperia UI (Sony) · ROG UI / ZenUI (ASUS)",
            brandKey = "Sony/ASUS",
            uiFamily = "Xperia UI · ROG Gaming UI",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "یافتن پورت‌ها و رام‌های سبک‌شده سونی اکسپریا، ZenUI و رابط گیمینگ ROG UI ایسوس.",
            summaryEn = "Community Xperia UI, ZenUI & gaming-focused ROG UI ports and debloated builds.",
            officialUrl = "https://xdaforums.com/search/?q=Xperia+UI+OR+ROG+UI+port",
            searchKeyword = "Xperia UI OR ROG UI OR ZenUI port",
            accentHex = 0xFFA855F7
        ),

        // Transsion (Infinix / Tecno / itel) · ZTE / RedMagic · Meizu Flyme
        CustomOemUiItem(
            id = "xos_hios_redmagic_flyme",
            name = "XOS / HiOS · RedMagic OS / MyOS · Flyme OS",
            brandKey = "Transsion/ZTE/Meizu",
            uiFamily = "XOS · HiOS · RedMagic · Flyme",
            status = MaintenanceStatus.EXPERIMENTAL,
            summaryFa = "رابط‌های کاستوم و پورت‌های کمیاب Infinix/Tecno (XOS/HiOS)، رابط گیمینگ Nubia RedMagic OS / MyOS و رابط روان Meizu Flyme OS.",
            summaryEn = "Niche community ports for Infinix/Tecno (XOS/HiOS), Nubia RedMagic OS / MyOS & Meizu Flyme OS.",
            officialUrl = "https://xdaforums.com/search/?q=Flyme+OR+RedMagic+OR+XOS+port",
            searchKeyword = "Flyme OR RedMagic OS OR XOS HiOS port",
            accentHex = 0xFF14B8A6
        ),

        // Universal Brand-Skin GSI Ports
        CustomOemUiItem(
            id = "oem_skin_gsi_universal",
            name = "OEM Skin GSI Ports (One UI · HyperOS · ColorOS · MyUX · Flyme)",
            brandKey = "Universal GSI",
            uiFamily = "Project Treble OEM-Skin GSIs",
            status = MaintenanceStatus.COMMUNITY,
            summaryFa = "اگر برای مدل گوشی‌ات پورت اختصاصی پیدا نشد، نسخه GSI رابط کاربری برندهای دیگر را از پروژه‌های Treble / Mystic GSI / Nippon GSI (و کانال‌های تلگرام) جستجو کن!",
            summaryEn = "When no device-specific port exists, search OEM-skin Project Treble GSIs (One UI, HyperOS, ColorOS, OxygenOS, Flyme) across web & Telegram.",
            officialUrl = "https://sourceforge.net/projects/mystic-gsi-updates/",
            searchKeyword = "GSI OneUI OR HyperOS OR ColorOS OR OxygenOS",
            accentHex = 0xFFFBBF24
        )
    )
}
