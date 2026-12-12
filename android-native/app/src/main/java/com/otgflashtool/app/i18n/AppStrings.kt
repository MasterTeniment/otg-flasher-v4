package com.otgflashtool.app.i18n

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean
) {
    FA("fa", "فارسی", "Persian", true),
    EN("en", "English", "English", false),
    AR("ar", "العربية", "Arabic", true),
    TR("tr", "Türkçe", "Turkish", false),
    ZH("zh", "中文 (简体)", "Chinese", false),
    RU("ru", "Русский", "Russian", false),
    ES("es", "Español", "Spanish", false),
    FR("fr", "Français", "French", false),
    DE("de", "Deutsch", "German", false),
    PT("pt", "Português", "Portuguese", false),
    HI("hi", "हिन्दी", "Hindi", false),
    ID("id", "Bahasa Indonesia", "Indonesian", false),
    JA("ja", "日本語", "Japanese", false),
    KO("ko", "한국어", "Korean", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            values().firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FA
    }
}

interface UiStrings {
    val appTitle: String
    val appSubtitle: String
    // Bottom nav
    val navFlash: String
    val navAdb: String
    val navRoot: String
    val navGuide: String
    val navLogs: String
    val navAbout: String
    // Language dialog
    val langDialogTitle: String
    val langDialogSubtitle: String
    val langPersianLabel: String
    val langEnglishLabel: String
    // Disclaimer dialog
    val disclaimerTitle: String
    val disclaimerLead: String
    val disclaimerBullet1: String
    val disclaimerBullet2: String
    val disclaimerBullet3: String
    val disclaimerCheckbox: String
    val disclaimerConfirm: String
    val closeBtn: String
    // USB Connection card
    val usbConnectedTitle: String
    val usbStatusTitle: String
    val usbReadyDefault: String
    val usbNoDevice: String
    val usbNoHostWarning: String
    val usbDevicesFound: (Int) -> String
    val usbDisconnect: String
    val usbScanConnect: String
    val usbConnect: String
    val usbDetectedProto: (String) -> String
    val usbDriverLabel: (String) -> String
    val usbConnecting: String
    val usbDisconnectedMsg: String
    val usbPermDenied: String
    val usbMassStorageStatus: (String) -> String
    val usbBrowseFlashBtn: String
    val safBrowserTitle: String
    val safBrowserDesc: String
    val safBrowserEmpty: String
    val safBrowserAutoFillSamBtn: (Int) -> String
    val safBrowserAutoFillDone: (Int) -> String
    val safBrowserLoadSlotDone: (String, String) -> String
    val safBrowserPickAnotherBtn: String
    val processing: String
    val cancelBtn: String
    val cancellingLabel: String
    val operationCancelledMsg: String
    val clearAllFilesBtn: String
    // 5-file Download Mode tab + Wireless + Multi-target
    val usbWirelessToggleTitle: String
    val wirelessIpLabel: String
    val wirelessPortLabel: String
    val wirelessConnectBtn: String
    val wirelessConnectedMsg: (String) -> String
    val wirelessConnectingMsg: String
    val slotsTitle: String
    val slotsDesc: String
    val slotBlTitle: String
    val slotBlHint: String
    val slotApTitle: String
    val slotApHint: String
    val slotCpTitle: String
    val slotCpHint: String
    val slotCscTitle: String
    val slotCscHint: String
    val slotUmsTitle: String
    val slotUmsHint: String
    val postFlashActionTitle: String
    val rebootActionNormal: String
    val rebootActionRedownload: String
    val rebootActionShutdown: String
    val rebootActionStay: String
    val verifyMd5Label: String
    val enhancedSpeedLabel: String
    val enhancedSpeedHint: String
    val advancedOptionsTitle: String
    val autoRepartitionCscLabel: String
    val autoRepartitionCscHint: String
    val eraseUserdataLabel: String
    val eraseUserdataHint: String
    val tflashLabel: String
    val tflashHint: String
    val repartitionLabel: String
    val repartitionHint: String
    val pickPitBtn: String
    val clearPitText: String
    val abSlotTitle: String
    val abAutoLabel: String
    val abSlotALabel: String
    val abSlotBLabel: String
    val abBothLabel: String
    val inspectPartitionsBtn: String
    val partitionsSelectedTitle: (Int, Int) -> String
    val rebootDeviceBtn: String
    val redownloadBtn: String
    val shutdownBtn: String
    val rebootDeviceSentMsg: String
    val flashDangerConfirmTitle: String
    val flashDangerConfirmBtn: String
    val readPitBtn: String
    val startFlashBtn: String
    val startFlashMultiBtn: (Int) -> String
    val flashAllUsbBtn: (Int) -> String
    val multiTargetStatusTitle: String
    val pitTableTitle: (Int) -> String
    val flashPassMsg: String
    val notifFlashTitle: String
    val notifFlashKeepConnected: String
    val notifFastbootTitle: (String) -> String
    // ADB & Fastboot tab
    val adbCardTitle: String
    val adbModeBadge: (String) -> String
    val adbSideloadModeHint: String
    val adbCmdLabel: String
    val adbRunShellBtn: String
    val adbEmptyOutput: String
    val adbRebootSent: (String) -> String
    val adbRestartBtn: String
    val adbEdlBtn: String
    val adbSafeModeBtn: String
    val adbSafeModeSentMsg: String
    val adbSafeModeNonRootMsg: String
    val twrpCardTitle: String
    val twrpCardDesc: String
    val twrpSideloadActiveNotice: String
    val twrpPickZipBtn: String
    val twrpDirectFlashBtn: String
    val twrpFlashDone: (String) -> String
    val twrpStartSideloadBtn: String
    val twrpCancelSideloadBtn: String
    val twrpCancelSideloadDone: String
    val twrpWipeCacheBtn: String
    val twrpWipeCacheDone: String
    val adbPushTitle: String
    val adbPushPathLabel: String
    val adbPushPickBtn: String
    val adbPushSendBtn: String
    val adbPushDone: (String) -> String
    val adbInstallApkBtn: String
    val adbInstallApkDone: (String) -> String
    val recoveryBackupCardTitle: String
    val recoveryBackupCardDesc: String
    val recoveryBackupStartBtn: String
    val recoveryBackupDoneMsg: (String) -> String
    val recoveryRestorePickBtn: String
    val recoveryRestoreStartBtn: String
    val recoveryRestoreDoneMsg: (String) -> String
    val recoveryRestoreConfirmTitle: String
    val recoveryRestoreConfirmBody: (String) -> String
    val recoveryRestoreConfirmBtn: String
    val fastbootCardTitle: String
    val fastbootPartLabel: String
    val fastbootPickImg: String
    val fastbootFlashBtn: String
    val fastbootRebootBtn: String
    val fastbootFlashDone: (String) -> String
    val fastbootOemSectionTitle: String
    val fastbootOemSectionDesc: String
    val fastbootCheckUnlockBtn: String
    val fastbootUnlockBtn: String
    val fastbootLockBtn: String
    val fastbootOemConfirmTitle: String
    val fastbootOemUnlockConfirmBody: String
    val fastbootOemLockConfirmBody: String
    val fastbootOemConfirmBtn: String
    val fastbootInspectBtn: String
    val fastbootFastbootdBtn: String
    val fastbootSlotABtn: String
    val fastbootSlotBBtn: String
    val fastbootProtectedConfirmTitle: String
    val fastbootProtectedConfirmBody: (String) -> String
    val fastbootProtectedConfirmBtn: String
    val fastbootRecoveryBtn: String
    val fastbootBootloaderBtn: String
    val fastbootEdlBtn: String
    val edlConfirmTitle: String
    val edlConfirmBody: String
    val edlConfirmBtn: String
    // Samsung OTG AT Modem & CSC Changer
    val samCscCardTitle: String
    val samCscCardDesc: String
    val samCscCodeLabel: String
    val samCscReadInfoBtn: String
    val samCscChangeBtn: String
    val samCscRebootBtn: String
    val samCscChangedMsg: (String) -> String
    val samCscConfirmTitle: String
    val samCscConfirmBody: (String) -> String
    // Magisk & ADB Sideload toolkit
    val magiskCardTitle: String
    val magiskCardDesc: String
    val magiskDownloadBtn: String
    val magiskConvertBtn: String
    val magiskConvertNote: String
    val magiskConvertDone: (String) -> String
    val magiskInvalidApkError: String
    val sideloadTitle: String
    val sideloadReadyTitle: String
    val sideloadAutoSyncedNote: (String) -> String
    val adbToolsCollapsedInSideloadTitle: (Boolean) -> String
    val sideloadPickZip: String
    val sideloadFlashBtn: String
    val sideloadDoneMsg: String
    // Guide tab
    val guide1Title: String
    val guide1Host: String
    val guide1Target: String
    val guide1Note: String
    val guideDevTitle: String
    val guideDevBody: String
    val guideDevToggleTitle: String
    val guideDevToggleSubtitle: String
    val guideDevSteps: String
    val guide2Title: String
    val guide2Body: String
    val guide3Title: String
    val guide3Body: String
    val guide4Title: String
    val guide4Body: String
    val guide5Title: String
    val guide5Body: String
    val guideFullDlToggleTitle: String
    val guideFullDlToggleSubtitle: String
    val guideFullDlSections: String
    // Logs & Bug report
    val logsTitle: (Int) -> String
    val copyBtn: String
    val clearBtn: String
    val logsCopiedMsg: String
    val bugReportBtn: String
    val bugReportDialogTitle: String
    val bugReportAutoSpecsTitle: String
    val bugReportDescLabel: String
    val bugReportDescHint: String
    val bugReportSendEmailBtn: String
    val bugReportCopyBtn: String
    val bugReportGithubBtn: String
    val bugReportCopiedMsg: String
    val hostSpecsCardTitle: String
    val hostSpecsCopyBtn: String
    val hostSpecsCopiedMsg: String
    // About & Settings tab & Non-intrusive Update Checker
    val settingsCardTitle: String
    val settingsLangLabel: String
    val updateCardTitle: String
    val updateCheckBtn: String
    val updateCheckingMsg: String
    val updateUpToDateMsg: (String) -> String
    val updateAvailableMsg: (String) -> String
    val updateCheckFailedMsg: (String) -> String
    val updateMarketNote: String
    val updateOpenReleaseBtn: String
    val updateAutoCheckLabel: String
    val updateAutoCheckHint: String
    val aboutTitle: String
    val aboutVersionLine: (String) -> String
    val aboutDesc: String
    val githubCardTitle: String
    val githubOpenRepo: String
    val githubOpenReleases: String
    val socialCardTitle: String
    val socialCardSubtitle: String
    val contactEmailLabel: String
    val contactEmailCopied: String
    val complianceCardTitle: String
    val complianceBody: String
    val showDisclaimerAgain: String
    // Crash recovery dialog
    val crashDialogTitle: String
    val crashDialogSubtitle: String
    val crashCopyBtn: String
    val crashSendBugBtn: String
    val crashCopiedMsg: String
}

/**
 * Lightweight lazy language registry with an intentionally empty `<clinit>()`
 * so 32-bit Android Runtime (ART) verifiers never hit method/code-size limits.
 */
object AppStrings {
    @Volatile
    private var cachedLang: AppLanguage? = null

    @Volatile
    private var cachedStrings: UiStrings? = null

    fun of(lang: AppLanguage): UiStrings {
        val currentLang = cachedLang
        val currentStrings = cachedStrings
        if (currentLang == lang && currentStrings != null) {
            return currentStrings
        }
        val created: UiStrings = when (lang) {
            AppLanguage.FA -> FaStrings()
            AppLanguage.EN -> DefaultEnStrings()
            AppLanguage.AR -> ArStrings()
            AppLanguage.TR -> TrStrings()
            AppLanguage.ZH -> ZhStrings()
            AppLanguage.RU -> RuStrings()
            AppLanguage.ES -> EsStrings()
            AppLanguage.FR -> FrStrings()
            AppLanguage.DE -> DeStrings()
            AppLanguage.PT -> PtStrings()
            AppLanguage.HI -> HiStrings()
            AppLanguage.ID -> IdStrings()
            AppLanguage.JA -> JaStrings()
            AppLanguage.KO -> KoStrings()
        }
        cachedLang = lang
        cachedStrings = created
        return created
    }
}
