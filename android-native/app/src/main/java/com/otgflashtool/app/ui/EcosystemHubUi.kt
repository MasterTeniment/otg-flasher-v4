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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.tools.AltMobileOsItem
import com.otgflashtool.app.tools.CatalogSearchLink
import com.otgflashtool.app.tools.CustomKernelCatalogItem
import com.otgflashtool.app.tools.CustomOemUiItem
import com.otgflashtool.app.tools.CustomRomCatalogItem
import com.otgflashtool.app.tools.CustomRomRecoveryEngine
import com.otgflashtool.app.tools.DeviceSpecProfile
import com.otgflashtool.app.tools.EcosystemCatalogEngine
import com.otgflashtool.app.tools.EcosystemTabCategory
import com.otgflashtool.app.tools.MaintenanceStatus
import com.otgflashtool.app.tools.OnlinePatchCategoryItem
import com.otgflashtool.app.tools.RootMethodCatalogItem
import java.util.Locale

private const val PAGE_STEP = 10

@Composable
fun EcosystemDiscoveryHubCard(
    isFa: Boolean,
    activeProfile: DeviceSpecProfile,
    onOpenExternalUrl: (String) -> Unit,
    initiallyExpanded: Boolean = false
) {
    // Collapsed by default so opening ROM Library or Root Sub-tab 5 is instant (< 5ms)
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }
    // Default to a focused section instead of dumping all 114 cards synchronously
    var selectedTab by remember { mutableStateOf(EcosystemTabCategory.CUSTOM_OEM_UI) }
    var selectedOemBrand by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var customWebQuery by remember { mutableStateOf("") }
    var visibleLimit by remember(selectedTab, selectedOemBrand, searchQuery) { mutableIntStateOf(PAGE_STEP) }
    var showUnofficialWarningDialog by remember { mutableStateOf<CatalogSearchLink?>(null) }

    val totalCount = remember {
        EcosystemCatalogEngine.CUSTOM_OEM_UIS.size +
            EcosystemCatalogEngine.ALL_WORLD_ROMS.size +
            EcosystemCatalogEngine.CUSTOM_KERNELS.size +
            EcosystemCatalogEngine.ALTERNATIVE_MOBILE_OS.size +
            EcosystemCatalogEngine.ROOT_METHODS_CATALOG.size +
            EcosystemCatalogEngine.ONLINE_PATCH_CATEGORIES.size
    }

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
                    Icons.Default.Language,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(21.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFa) {
                            "فایندر جهانی (Custom One UI و برندها · رام · کرنل · تلگرام · کالی · پچ)"
                        } else {
                            "Global Finder (Custom One UI & Skins · ROMs · Kernels · Telegram · Patches)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = if (isFa) {
                            "$totalCount مورد (${EcosystemCatalogEngine.CUSTOM_OEM_UIS.size} رابط کاستوم · ${EcosystemCatalogEngine.ALL_WORLD_ROMS.size} رام · ${EcosystemCatalogEngine.CUSTOM_KERNELS.size} کرنل + جستجوی تلگرام)"
                        } else {
                            "$totalCount entries (${EcosystemCatalogEngine.CUSTOM_OEM_UIS.size} OEM UIs · ${EcosystemCatalogEngine.ALL_WORLD_ROMS.size} ROMs · ${EcosystemCatalogEngine.CUSTOM_KERNELS.size} Kernels + Telegram)"
                        },
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF7DD3FC)
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(22.dp)
                )
            }

            if (isExpanded) {
                val q = searchQuery.trim().lowercase(Locale.US)

                val filteredOemUis = remember(q, selectedTab, selectedOemBrand) {
                    if (selectedTab != EcosystemTabCategory.ALL && selectedTab != EcosystemTabCategory.CUSTOM_OEM_UI) emptyList()
                    else EcosystemCatalogEngine.CUSTOM_OEM_UIS.filter {
                        (selectedOemBrand == "ALL" || it.brandKey == selectedOemBrand) &&
                            (q.isEmpty() ||
                                it.name.lowercase(Locale.US).contains(q) ||
                                it.brandKey.lowercase(Locale.US).contains(q) ||
                                it.uiFamily.lowercase(Locale.US).contains(q) ||
                                it.summaryFa.lowercase(Locale.US).contains(q) ||
                                it.summaryEn.lowercase(Locale.US).contains(q))
                    }
                }

                val filteredRoms = remember(q, selectedTab) {
                    if (selectedTab != EcosystemTabCategory.ALL && selectedTab != EcosystemTabCategory.CUSTOM_ROMS) emptyList()
                    else if (q.isEmpty()) EcosystemCatalogEngine.ALL_WORLD_ROMS
                    else EcosystemCatalogEngine.ALL_WORLD_ROMS.filter {
                        it.name.lowercase(Locale.US).contains(q) ||
                            it.family.lowercase(Locale.US).contains(q) ||
                            it.summaryFa.lowercase(Locale.US).contains(q) ||
                            it.summaryEn.lowercase(Locale.US).contains(q) ||
                            it.tags.any { t -> t.contains(q) }
                    }
                }

                val filteredKernels = remember(q, selectedTab) {
                    if (selectedTab != EcosystemTabCategory.ALL && selectedTab != EcosystemTabCategory.CUSTOM_KERNELS) emptyList()
                    else if (q.isEmpty()) EcosystemCatalogEngine.CUSTOM_KERNELS
                    else EcosystemCatalogEngine.CUSTOM_KERNELS.filter {
                        it.name.lowercase(Locale.US).contains(q) ||
                            it.typeLabel.lowercase(Locale.US).contains(q) ||
                            it.summaryFa.lowercase(Locale.US).contains(q) ||
                            it.summaryEn.lowercase(Locale.US).contains(q)
                    }
                }

                val filteredAltOs = remember(q, selectedTab) {
                    if (selectedTab != EcosystemTabCategory.ALL && selectedTab != EcosystemTabCategory.ALT_OS_NETHUNTER) emptyList()
                    else if (q.isEmpty()) EcosystemCatalogEngine.ALTERNATIVE_MOBILE_OS
                    else EcosystemCatalogEngine.ALTERNATIVE_MOBILE_OS.filter {
                        it.name.lowercase(Locale.US).contains(q) ||
                            it.categoryLabelFa.lowercase(Locale.US).contains(q) ||
                            it.categoryLabelEn.lowercase(Locale.US).contains(q) ||
                            it.summaryFa.lowercase(Locale.US).contains(q) ||
                            it.summaryEn.lowercase(Locale.US).contains(q) ||
                            it.compatibilityFa.lowercase(Locale.US).contains(q) ||
                            it.compatibilityEn.lowercase(Locale.US).contains(q)
                    }
                }

                val filteredRootMethods = remember(q, selectedTab) {
                    if (selectedTab != EcosystemTabCategory.ALL && selectedTab != EcosystemTabCategory.ROOT_FILES) emptyList()
                    else if (q.isEmpty()) EcosystemCatalogEngine.ROOT_METHODS_CATALOG
                    else EcosystemCatalogEngine.ROOT_METHODS_CATALOG.filter {
                        it.name.lowercase(Locale.US).contains(q) ||
                            it.androidRange.lowercase(Locale.US).contains(q) ||
                            it.summaryFa.lowercase(Locale.US).contains(q) ||
                            it.summaryEn.lowercase(Locale.US).contains(q)
                    }
                }

                val filteredPatches = remember(q, selectedTab) {
                    if (selectedTab != EcosystemTabCategory.ALL && selectedTab != EcosystemTabCategory.ONLINE_PATCHES) emptyList()
                    else if (q.isEmpty()) EcosystemCatalogEngine.ONLINE_PATCH_CATEGORIES
                    else EcosystemCatalogEngine.ONLINE_PATCH_CATEGORIES.filter {
                        it.titleFa.lowercase(Locale.US).contains(q) ||
                            it.titleEn.lowercase(Locale.US).contains(q) ||
                            it.summaryFa.lowercase(Locale.US).contains(q) ||
                            it.summaryEn.lowercase(Locale.US).contains(q) ||
                            it.searchKeywords.lowercase(Locale.US).contains(q)
                    }
                }

                fun requestOpenLink(link: CatalogSearchLink) {
                    if (link.isUnofficialWeb) {
                        showUnofficialWarningDialog = link
                    } else {
                        onOpenExternalUrl(link.url)
                    }
                }

                // Prominent Unofficial / Third-Party Web Search Warning Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF78350F).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(9.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isFa) {
                                "هشدار منابع غیررسمی: دکمه‌های «کانال‌های تلگرام (t.me) / گوگل / DuckDuckGo / XDA / SourceForge / AFH / 4PDA» برای پیدا کردن پورت‌ها، رام‌ها و کرنل‌هایی است که در سایت اصلی نیستند. پیش از فلش هر فایل از تلگرام یا وب، کدنام دقیق گوشی، بیت/ARB و SHA-256 را بررسی کنید."
                            } else {
                                "Unofficial source warning: Telegram (t.me) and web-wide buttons (Google / DuckDuckGo / XDA / SourceForge / AFH / 4PDA) locate builds not hosted on official sites. Verify exact codename, Binary/ARB & SHA-256 before flashing."
                            },
                            fontSize = 10.sp,
                            color = Color(0xFFFDE68A),
                            lineHeight = 15.sp
                        )
                    }
                }

                // Universal Free-Text Web Search Box (URLs built lazily only on tap)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = if (isFa) {
                            "جستجوی آزاد در کل اینترنت برای ${activeProfile.model} (${activeProfile.codename}):"
                        } else {
                            "Search the Entire Web for ${activeProfile.model} (${activeProfile.codename}):"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0)
                    )
                    OutlinedTextField(
                        value = customWebQuery,
                        onValueChange = { customWebQuery = it },
                        label = {
                            Text(
                                if (isFa) "هر اسم رام، کرنل، سیستم‌عامل یا پچ..."
                                else "Any ROM, kernel, OS, or patch name...",
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EcosystemCatalogEngine.WEB_SEARCH_PROVIDERS.forEach { provider ->
                            CompactLinkChip(
                                label = if (isFa) provider.labelFa else provider.labelEn,
                                isOfficial = false,
                                onClick = {
                                    val kw = customWebQuery.trim().ifBlank { "custom rom OR kernel OR nethunter" }
                                    requestOpenLink(
                                        EcosystemCatalogEngine.buildSingleWebSearchLink(
                                            providerId = provider.id,
                                            deviceProfile = activeProfile,
                                            itemKeyword = kw
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                // Category Filter Chips (static counts avoid filtering all 5 lists on every keystroke)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EcosystemTabCategory.entries.forEach { tab ->
                        val active = selectedTab == tab
                        val baseCount = when (tab) {
                            EcosystemTabCategory.ALL -> totalCount
                            EcosystemTabCategory.CUSTOM_OEM_UI -> EcosystemCatalogEngine.CUSTOM_OEM_UIS.size
                            EcosystemTabCategory.CUSTOM_ROMS -> EcosystemCatalogEngine.ALL_WORLD_ROMS.size
                            EcosystemTabCategory.CUSTOM_KERNELS -> EcosystemCatalogEngine.CUSTOM_KERNELS.size
                            EcosystemTabCategory.ALT_OS_NETHUNTER -> EcosystemCatalogEngine.ALTERNATIVE_MOBILE_OS.size
                            EcosystemTabCategory.ROOT_FILES -> EcosystemCatalogEngine.ROOT_METHODS_CATALOG.size
                            EcosystemTabCategory.ONLINE_PATCHES -> EcosystemCatalogEngine.ONLINE_PATCH_CATEGORIES.size
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF0284C7) else Color(0xFF0F172A))
                                .border(
                                    1.dp,
                                    if (active) Color(0xFF7DD3FC) else Color(0xFF334155),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedTab = tab }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${if (isFa) tab.labelFa else tab.labelEn} ($baseCount)",
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else Color(0xFFCBD5E1),
                                maxLines = 1
                            )
                        }
                    }
                }

                // In-catalog Filter Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = {
                        Text(
                            if (isFa) "فیلتر سریع در لیست (lineage، kali، windows، kernel، supersu...)"
                            else "Filter catalog (lineage, kali, windows, kernel, supersu...)",
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Brand Filter Strip when browsing Custom OEM UIs
                if (selectedTab == EcosystemTabCategory.CUSTOM_OEM_UI) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        EcosystemCatalogEngine.OEM_UI_BRAND_FILTERS.forEach { bk ->
                            val sel = selectedOemBrand == bk
                            val lbl = if (bk == "ALL") (if (isFa) "همه برندها" else "All Brands") else bk
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) Color(0xFF2563EB) else Color(0xFF1E293B))
                                    .clickable { selectedOemBrand = bk }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    fontSize = 9.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) Color.White else Color(0xFFCBD5E1),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Shared pagination budget across visible sections so at most visibleLimit cards are ever composed
                var remainingBudget = visibleLimit
                var totalMatched = 0

                if (filteredOemUis.isNotEmpty()) {
                    totalMatched += filteredOemUis.size
                    val slice = filteredOemUis.take(remainingBudget.coerceAtLeast(0))
                    if (slice.isNotEmpty()) {
                        SectionHeading(
                            title = if (isFa) "فایندر رابط‌های کاستوم (One UI · HyperOS · OxygenOS · ColorOS · NothingOS...)" else "Custom OEM UI Finder (One UI · HyperOS · OxygenOS · ColorOS · NothingOS...)",
                            accent = Color(0xFF3B82F6)
                        )
                        slice.forEach { uiItem ->
                            CustomOemUiRowCard(isFa, uiItem, activeProfile, ::requestOpenLink)
                        }
                        remainingBudget -= slice.size
                    }
                }

                if (filteredAltOs.isNotEmpty()) {
                    totalMatched += filteredAltOs.size
                    val slice = filteredAltOs.take(remainingBudget.coerceAtLeast(0))
                    if (slice.isNotEmpty()) {
                        SectionHeading(
                            title = if (isFa) "کالی نت‌هانتر و سیستم‌عامل‌های جایگزین / نادر (${filteredAltOs.size})" else "Kali NetHunter & Rare / Alternative Mobile OSes (${filteredAltOs.size})",
                            accent = Color(0xFFA855F7)
                        )
                        slice.forEach { os ->
                            AltOsRowCard(isFa, os, activeProfile, ::requestOpenLink)
                        }
                        remainingBudget -= slice.size
                    }
                }

                if (filteredRootMethods.isNotEmpty()) {
                    totalMatched += filteredRootMethods.size
                    val slice = filteredRootMethods.take(remainingBudget.coerceAtLeast(0))
                    if (slice.isNotEmpty()) {
                        SectionHeading(
                            title = if (isFa) "فایل‌ها و روش‌های روت — جدید و قدیمی (${filteredRootMethods.size})" else "Root Methods & Files — Modern & Legacy (${filteredRootMethods.size})",
                            accent = Color(0xFF10B981)
                        )
                        slice.forEach { rm ->
                            RootMethodRowCard(isFa, rm, activeProfile, ::requestOpenLink)
                        }
                        remainingBudget -= slice.size
                    }
                }

                if (filteredKernels.isNotEmpty()) {
                    totalMatched += filteredKernels.size
                    val slice = filteredKernels.take(remainingBudget.coerceAtLeast(0))
                    if (slice.isNotEmpty()) {
                        SectionHeading(
                            title = if (isFa) "کاستوم کرنل‌ها و GKI / KernelSU (${filteredKernels.size})" else "Custom Kernels & GKI / KernelSU (${filteredKernels.size})",
                            accent = Color(0xFFF97316)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0F172A), RoundedCornerShape(9.dp))
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(9.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = if (isFa) {
                                    "نکته کرنل: گوشی‌های اندروید ۱۲ تا ۱۵ معمولاً از GKI (مثل 5.10/5.15/6.1/6.6) استفاده می‌کنند. گوشی‌های قدیمی‌تر نیاز به کاستوم کرنل مخصوص کدنام ${activeProfile.codename} دارند."
                                } else {
                                    "Kernel tip: Android 12–15 devices typically use GKI kernels (5.10/5.15/6.1/6.6). Older devices need device-specific kernels matching ${activeProfile.codename}."
                                },
                                fontSize = 10.sp,
                                color = Color(0xFFFDBA74),
                                lineHeight = 14.sp
                            )
                        }
                        slice.forEach { kernel ->
                            CustomKernelRowCard(isFa, kernel, activeProfile, ::requestOpenLink)
                        }
                        remainingBudget -= slice.size
                    }
                }

                if (filteredRoms.isNotEmpty()) {
                    totalMatched += filteredRoms.size
                    val slice = filteredRoms.take(remainingBudget.coerceAtLeast(0))
                    if (slice.isNotEmpty()) {
                        SectionHeading(
                            title = if (isFa) "تمام کاستوم رام‌های دنیا (${filteredRoms.size})" else "All Custom ROMs Worldwide (${filteredRoms.size})",
                            accent = Color(0xFF8B5CF6)
                        )
                        slice.forEach { rom ->
                            CustomRomCatalogRowCard(isFa, rom, activeProfile, ::requestOpenLink)
                        }
                        remainingBudget -= slice.size
                    }
                }

                if (filteredPatches.isNotEmpty()) {
                    totalMatched += filteredPatches.size
                    val slice = filteredPatches.take(remainingBudget.coerceAtLeast(0))
                    if (slice.isNotEmpty()) {
                        SectionHeading(
                            title = if (isFa) "فایندر پچ و ماژول از اینترنت (${filteredPatches.size})" else "Online Patch & Module Finder (${filteredPatches.size})",
                            accent = Color(0xFF06B6D4)
                        )
                        slice.forEach { patch ->
                            OnlinePatchRowCard(isFa, patch, activeProfile, ::requestOpenLink)
                        }
                    }
                }

                if (totalMatched == 0) {
                    Text(
                        text = if (isFa) "موردی با این عبارت پیدا نشد — از کادر جستجوی آزاد وب در بالا استفاده کنید." else "No local catalog match — try the web-wide search box above.",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                } else if (visibleLimit < totalMatched) {
                    val left = totalMatched - visibleLimit
                    val step = left.coerceAtMost(PAGE_STEP)
                    OutlinedButton(
                        onClick = { visibleLimit += PAGE_STEP },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isFa) {
                                "نمایش $step مورد بعدی ($visibleLimit از $totalMatched)"
                            } else {
                                "Show $step more ($visibleLimit of $totalMatched)"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    val pendingLink = showUnofficialWarningDialog
    if (pendingLink != null) {
        AlertDialog(
            onDismissRequest = { showUnofficialWarningDialog = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFE2E8F0),
            icon = {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(28.dp))
            },
            title = {
                Text(
                    text = if (isFa) "هشدار ورود به جستجوی غیررسمی" else "Unofficial Web Search Warning",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    text = if (isFa) {
                        "این دکمه در سطح وب یا انجمن‌ها (${pendingLink.labelFa}) جستجو می‌کند و ممکن است نتایج مربوط به سایت‌های غیررسمی یا متفرقه را نشان دهد.\n\nقبل از دانلود یا فلش:\n• کدنام دقیق گوشی (${activeProfile.codename}) را مطابقت دهید.\n• چک‌سام SHA-256 و نظرات کاربران XDA را چک کنید.\n• فایل‌های نامطمئن خطر بریک شدن یا بدافزار دارند."
                    } else {
                        "This opens an external web/forum search (${pendingLink.labelEn}) that may include unofficial mirrors or third-party uploads.\n\nBefore flashing anything:\n• Verify exact device codename (${activeProfile.codename}).\n• Check SHA-256 checksums and community reviews.\n• Untrusted builds carry brick and malware risks."
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val url = pendingLink.url
                        showUnofficialWarningDialog = null
                        onOpenExternalUrl(url)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                ) {
                    Text(if (isFa) "متوجه شدم، باز کن" else "I Understand, Open")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showUnofficialWarningDialog = null }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun SectionHeading(title: String, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalDivider(color = Color(0xFF1E293B))
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = accent
        )
    }
}

@Composable
private fun StatusTag(status: MaintenanceStatus, isFa: Boolean) {
    val c = Color(status.colorHex)
    Box(
        modifier = Modifier
            .background(c.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .border(0.8.dp, c.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (isFa) status.labelFa else status.labelEn,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = c,
            maxLines = 1
        )
    }
}

/**
 * Lightweight chip replacing Material3 Button/OutlinedButton inside dense catalog cards
 * to eliminate multi-pass FlowRow layout and elevation/minTouchTarget overhead.
 */
@Composable
private fun CompactLinkChip(
    label: String,
    isOfficial: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isOfficial) Color(0xFF059669) else Color(0xFF1E293B)
    val borderCol = if (isOfficial) Color(0xFF34D399).copy(alpha = 0.6f) else Color(0xFF334155)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(0.8.dp, borderCol, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isOfficial) Icons.Default.OpenInNew else Icons.Default.Warning,
            contentDescription = null,
            tint = if (isOfficial) Color.White else Color(0xFFFBBF24),
            modifier = Modifier.size(11.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (isOfficial) FontWeight.Bold else FontWeight.Medium,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun LazyCatalogLinkRow(
    isFa: Boolean,
    officialUrl: String,
    activeProfile: DeviceSpecProfile,
    itemKeyword: String,
    suffix: String = "",
    onRequestOpen: (CatalogSearchLink) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (officialUrl.isNotBlank()) {
            CompactLinkChip(
                label = if (isFa) "سایت اصلی" else "Official",
                isOfficial = true,
                onClick = {
                    onRequestOpen(
                        CatalogSearchLink(
                            labelFa = "منبع اصلی",
                            labelEn = "Official",
                            url = officialUrl,
                            isUnofficialWeb = false
                        )
                    )
                }
            )
        }
        EcosystemCatalogEngine.CARD_SEARCH_PROVIDERS.forEach { provider ->
            CompactLinkChip(
                label = if (isFa) provider.labelFa else provider.labelEn,
                isOfficial = false,
                onClick = {
                    onRequestOpen(
                        EcosystemCatalogEngine.buildSingleWebSearchLink(
                            providerId = provider.id,
                            deviceProfile = activeProfile,
                            itemKeyword = itemKeyword,
                            suffix = suffix
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun CustomOemUiRowCard(
    isFa: Boolean,
    item: CustomOemUiItem,
    activeProfile: DeviceSpecProfile,
    onRequestOpen: (CatalogSearchLink) -> Unit
) {
    val accent = Color(item.accentHex)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                StatusTag(item.status, isFa)
            }
            Text("${item.brandKey} · ${item.uiFamily}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = accent)
            Text(if (isFa) item.summaryFa else item.summaryEn, fontSize = 10.sp, color = Color(0xFFCBD5E1), lineHeight = 14.sp)
            LazyCatalogLinkRow(isFa, item.officialUrl, activeProfile, item.searchKeyword, "", onRequestOpen)
        }
    }
}

@Composable
private fun CustomRomCatalogRowCard(
    isFa: Boolean,
    item: CustomRomCatalogItem,
    activeProfile: DeviceSpecProfile,
    onRequestOpen: (CatalogSearchLink) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                StatusTag(item.status, isFa)
            }
            Text(item.family, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF93C5FD))
            Text(if (isFa) item.summaryFa else item.summaryEn, fontSize = 10.sp, color = Color(0xFFCBD5E1), lineHeight = 14.sp)
            LazyCatalogLinkRow(isFa, item.officialUrl, activeProfile, item.searchKeyword, "ROM", onRequestOpen)
        }
    }
}

@Composable
private fun CustomKernelRowCard(
    isFa: Boolean,
    item: CustomKernelCatalogItem,
    activeProfile: DeviceSpecProfile,
    onRequestOpen: (CatalogSearchLink) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFFF97316).copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .padding(9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                StatusTag(item.status, isFa)
            }
            Text(
                text = item.typeLabel + if (item.supportsKernelSuNote) (if (isFa) " · سازگار با KernelSU/APatch" else " · KernelSU/APatch ready") else "",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFFDBA74)
            )
            Text(if (isFa) item.summaryFa else item.summaryEn, fontSize = 10.sp, color = Color(0xFFCBD5E1), lineHeight = 14.sp)
            LazyCatalogLinkRow(isFa, item.officialUrl, activeProfile, item.searchKeyword, "", onRequestOpen)
        }
    }
}

@Composable
private fun AltOsRowCard(
    isFa: Boolean,
    item: AltMobileOsItem,
    activeProfile: DeviceSpecProfile,
    onRequestOpen: (CatalogSearchLink) -> Unit
) {
    val borderColor = if (item.isFeatured) Color(0xFFA855F7).copy(alpha = 0.7f) else Color(0xFF334155)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (item.isFeatured) Color(0xFF1E1B4B).copy(alpha = 0.4f) else Color(0xFF0F172A), RoundedCornerShape(10.dp))
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                StatusTag(item.status, isFa)
            }
            Text(if (isFa) item.categoryLabelFa else item.categoryLabelEn, fontSize = 9.sp, color = Color(0xFFD8B4FE), fontWeight = FontWeight.SemiBold)
            Text(if (isFa) item.summaryFa else item.summaryEn, fontSize = 10.sp, color = Color(0xFFCBD5E1), lineHeight = 14.sp)
            Text(
                text = (if (isFa) "سازگاری: " else "Devices: ") + (if (isFa) item.compatibilityFa else item.compatibilityEn),
                fontSize = 9.sp,
                color = Color(0xFF93C5FD),
                lineHeight = 13.sp
            )
            LazyCatalogLinkRow(isFa, item.officialUrl, activeProfile, item.searchKeyword, "", onRequestOpen)
        }
    }
}

@Composable
private fun RootMethodRowCard(
    isFa: Boolean,
    item: RootMethodCatalogItem,
    activeProfile: DeviceSpecProfile,
    onRequestOpen: (CatalogSearchLink) -> Unit
) {
    val borderCol = when (item.status) {
        MaintenanceStatus.AVOID_WARNING -> Color(0xFFEF4444).copy(alpha = 0.65f)
        MaintenanceStatus.LEGACY -> Color(0xFFF59E0B).copy(alpha = 0.55f)
        else -> Color(0xFF10B981).copy(alpha = 0.35f)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
            .border(1.dp, borderCol, RoundedCornerShape(10.dp))
            .padding(9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                StatusTag(item.status, isFa)
            }
            Text(
                text = "${item.androidRange} · ${if (item.isOpenSource) (if (isFa) "متن‌باز" else "Open-Source") else (if (isFa) "بسته‌متن" else "Closed-Source")}",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF6EE7B7)
            )
            Text(if (isFa) item.summaryFa else item.summaryEn, fontSize = 10.sp, color = Color(0xFFCBD5E1), lineHeight = 14.sp)
            if (item.warningFa.isNotBlank() || item.warningEn.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF7F1D1D).copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                        .border(0.8.dp, Color(0xFFEF4444).copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                        .padding(6.dp)
                ) {
                    Text(
                        text = if (isFa) item.warningFa else item.warningEn,
                        fontSize = 9.sp,
                        color = Color(0xFFFECACA),
                        lineHeight = 13.sp
                    )
                }
            }
            if (item.hasDownloadableLink) {
                LazyCatalogLinkRow(isFa, item.officialUrl, activeProfile, item.searchKeyword, "", onRequestOpen)
            }
        }
    }
}

@Composable
private fun OnlinePatchRowCard(
    isFa: Boolean,
    item: OnlinePatchCategoryItem,
    activeProfile: DeviceSpecProfile,
    onRequestOpen: (CatalogSearchLink) -> Unit
) {
    val accent = Color(item.colorHex)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(if (isFa) item.titleFa else item.titleEn, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White, modifier = Modifier.weight(1f))
            }
            Text(if (isFa) item.summaryFa else item.summaryEn, fontSize = 10.sp, color = Color(0xFFCBD5E1), lineHeight = 14.sp)
            LazyCatalogLinkRow(isFa, item.officialUrl, activeProfile, item.searchKeywords, "", onRequestOpen)
        }
    }
}

/**
 * Self-contained Online Patch & Root File Finder wrapper placed inside Root tab sub-tab 5.
 * Uses only official Android HTTPS browser intent launch with strict warning dialog for unofficial web searches.
 */
@Composable
fun QuickOnlinePatchAndRootSection(isFa: Boolean) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val hostProfile = remember(context) { CustomRomRecoveryEngine.detectHostProfile(context) }
    EcosystemDiscoveryHubCard(
        isFa = isFa,
        activeProfile = hostProfile,
        onOpenExternalUrl = { url ->
            if (url.startsWith("https://")) {
                runCatching { uriHandler.openUri(url) }
            }
        },
        initiallyExpanded = false
    )
}
