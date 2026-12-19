package com.otgflashtool.app.i18n

open class DefaultEnStrings : UiStrings {
    override val appTitle = "OTG FlashTool"
    override val appSubtitle = "Mobile USB Firmware Flasher · ADB · Fastboot"
    override val navFlash = "Flash"
    override val navAdb = "ADB"
    override val navRoot = "Root"
    override val navGuide = "Guide"
    override val navLogs = "Logs"
    override val navAbout = "Settings"
    override val langDialogTitle = "Choose Language / انتخاب زبان"
    override val langDialogSubtitle = "Select your preferred app language (can be changed anytime in Settings):"
    override val langPersianLabel = "فارسی (Persian)"
    override val langEnglishLabel = "English"
    override val disclaimerTitle = "Safety Warning & Liability Disclaimer"
    override val disclaimerLead = "This application is an advanced USB OTG utility designed for developers and technicians."
    override val disclaimerBullet1 = "• You accept full responsibility for any device bricking, data loss, wrong firmware selection, or voided warranty on the target device."
    override val disclaimerBullet2 = "• This app makes zero modifications to the host device OS, requires no Root access, and neither hosts nor distributes any copyrighted firmware files."
    override val disclaimerBullet3 = "• All operations run strictly over the official Android USB Host API (UsbManager) to an external target device connected via OTG."
    override val disclaimerCheckbox = "I have read the terms above and accept full responsibility for flashing an external device."
    override val disclaimerConfirm = "Accept & Continue"
    override val closeBtn = "Close"
    override val usbConnectedTitle = "USB Hardware Connected"
    override val usbStatusTitle = "USB OTG Port Status"
    override val usbReadyDefault = "Ready — connect OTG adapter to host phone and regular USB cable to target phone"
    override val usbNoDevice = "No USB device detected — verify OTG cable direction"
    override val usbNoHostWarning = "Warning: This host phone does not report Android USB OTG Host support"
    override val usbDevicesFound: (Int) -> String = { n -> "$n external USB device(s) detected — tap to connect" }
    override val usbDisconnect = "Disconnect"
    override val usbScanConnect = "Scan & Connect"
    override val usbConnect = "Connect"
    override val usbDetectedProto: (String) -> String = { p -> "Detected protocol: $p" }
    override val usbDriverLabel: (String) -> String = { d -> "Built-in driver: $d" }
    override val usbConnecting = "Connecting & auto-detecting protocol..."
    override val usbDisconnectedMsg = "Disconnected"
    override val usbPermDenied = "USB permission was denied"
    override val usbMassStorageStatus: (String) -> String = { d -> "USB Flash Drive ($d) detected — OTG cable is healthy ✅. Keeping usb-storage active for Android SAF; tap 'Browse USB Flash / Folder (SAF)' to load firmware or ZIP files." }
    override val usbBrowseFlashBtn = "Browse USB Flash / Folder (SAF)"
    override val safBrowserTitle = "USB Flash Drive & Folder Firmware Browser (SAF)"
    override val safBrowserDesc = "Load Samsung 5-file archives, TWRP ZIPs, APKs, or Fastboot/Recovery .img files directly from your attached USB flash drive or folder:"
    override val safBrowserEmpty = "No flashable files (.tar, .tar.md5, .zip, .apk, .img, .pit) found in this folder."
    override val safBrowserAutoFillSamBtn: (Int) -> String = { n -> "Auto-Load $n Samsung Slots (BL/AP/CP/CSC)" }
    override val safBrowserAutoFillDone: (Int) -> String = { n -> "$n Samsung firmware slots loaded automatically ✅" }
    override val safBrowserLoadSlotDone: (String, String) -> String = { name, slot -> "Loaded $name into $slot ✅" }
    override val safBrowserPickAnotherBtn = "Choose Another Drive / Folder"
    override val processing = "Processing..."
    override val cancelBtn = "Cancel"
    override val cancellingLabel = "Cancelling operation safely..."
    override val operationCancelledMsg = "Operation cancelled by user"
    override val clearAllFilesBtn = "Clear All"
    override val usbWirelessToggleTitle = "Wireless Mode (Galaxy Watch / Wi-Fi TCP 13579)"
    override val wirelessIpLabel = "Host IP"
    override val wirelessPortLabel = "TCP Port"
    override val wirelessConnectBtn = "Connect Wi-Fi"
    override val wirelessConnectedMsg: (String) -> String = { ep -> "Wireless Download Mode connected ($ep)" }
    override val wirelessConnectingMsg = "Connecting wirelessly to Download Mode..."
    override val slotsTitle = "5-File Firmware Slots (Download Mode)"
    override val slotsDesc = "Pick local .tar, .tar.md5, or .lz4 firmware files via Android SAF. Supports protocol v2/v3, 1MB Enhanced Speed, Wireless TCP 13579, and Multi-Target USB Hub flashing."
    override val slotBlTitle = "Bootloader"
    override val slotBlHint = "BL_...tar.md5 file"
    override val slotApTitle = "System & Kernel"
    override val slotApHint = "AP_...tar.md5 file"
    override val slotCpTitle = "Modem / Baseband"
    override val slotCpHint = "CP_...tar.md5 file"
    override val slotCscTitle = "Region & Carrier"
    override val slotCscHint = "CSC or HOME_CSC file"
    override val slotUmsTitle = "Userdata (UMS)"
    override val slotUmsHint = "UMS / USERDATA_...tar.md5 file"
    override val postFlashActionTitle = "Post-Flash Target Action:"
    override val rebootActionNormal = "Reboot"
    override val rebootActionRedownload = "Redownload"
    override val rebootActionShutdown = "Shutdown"
    override val rebootActionStay = "Stay"
    override val verifyMd5Label = "Verify .tar.md5 Checksum before flashing"
    override val enhancedSpeedLabel = "Enhanced Speed Mode (1MB parts on Loke v3+)"
    override val enhancedSpeedHint = "Minimizes USB ACK round-trips; automatically falls back to 128KB if the target bootloader rejects 1MB."
    override val advancedOptionsTitle = "Advanced Options (A/B, PIT, TFlash, Userdata, Speed)"
    override val autoRepartitionCscLabel = "Smart Auto Re-Partition from regular CSC"
    override val autoRepartitionCscHint = "Automatically extracts & applies .pit when a non-HOME CSC package is loaded."
    override val eraseUserdataLabel = "Erase / Recreate Userdata"
    override val eraseUserdataHint = "Wipes and recreates the target userdata partition (factory reset)."
    override val tflashLabel = "TFlash Mode (SD Card Target)"
    override val tflashHint = "Directs compatible legacy bootloaders to flash onto an inserted microSD card."
    override val repartitionLabel = "Manual Re-Partition (Apply PIT Table)"
    override val repartitionHint = "Writes a selected .pit file (or extracts .pit from CSC) before flashing."
    override val pickPitBtn = "Pick .pit File"
    override val clearPitText = "Clear PIT"
    override val abSlotTitle = "Target A/B Slot (Real A/B models e.g. A55 / S25)"
    override val abAutoLabel = "Auto"
    override val abSlotALabel = "Slot A"
    override val abSlotBLabel = "Slot B"
    override val abBothLabel = "Both (A+B)"
    override val inspectPartitionsBtn = "Inspect & Select Partitions"
    override val partitionsSelectedTitle: (Int, Int) -> String = { sel, total -> "Selected Partitions to Flash ($sel / $total)" }
    override val rebootDeviceBtn = "Reboot"
    override val redownloadBtn = "Redownload"
    override val shutdownBtn = "Shutdown"
    override val rebootDeviceSentMsg = "Power/Reboot command sent from Download Mode"
    override val flashDangerConfirmTitle = "Confirm Advanced Flash Options"
    override val flashDangerConfirmBtn = "Confirm & Flash"
    override val readPitBtn = "Read PIT"
    override val startFlashBtn = "Start Flash"
    override val startFlashMultiBtn: (Int) -> String = { n -> "Flash ($n files)" }
    override val flashAllUsbBtn: (Int) -> String = { n -> "Flash All $n USB Targets (Hub)" }
    override val multiTargetStatusTitle = "Concurrent Multi-Target Progress (USB Hub)"
    override val pitTableTitle: (Int) -> String = { n -> "Target Device PIT Table ($n partitions)" }
    override val flashPassMsg = "PASS! All selected firmware slots flashed successfully"
    override val notifFlashTitle = "USB OTG Flashing"
    override val notifFlashKeepConnected = "Do not disconnect the OTG cable until flashing finishes"
    override val notifFastbootTitle: (String) -> String = { p -> "Fastboot Flash ($p)" }
    override val adbCardTitle = "ADB Controls (Reboot Modes & Shell)"
    override val adbModeBadge: (String) -> String = { m -> "Active ADB Mode: $m" }
    override val adbSideloadModeHint = "Target is currently in 'ADB Sideload' mode; Shell & Reboot are disabled here—only Sideload .zip transfers are accepted."
    override val adbCmdLabel = "ADB Shell Command"
    override val adbRunShellBtn = "Run Shell Command"
    override val adbEmptyOutput = "(empty output)"
    override val adbRebootSent: (String) -> String = { t -> "Reboot command sent to: $t" }
    override val adbRestartBtn = "Restart"
    override val adbEdlBtn = "EDL (9008)"
    override val adbSafeModeBtn = "Safe Mode"
    override val adbSafeModeSentMsg = "Safe Mode reboot command sent ✅"
    override val adbSafeModeNonRootMsg = "Target power menu opened — long-press 'Power off' for Safe Mode (target is non-rooted)."
    override val twrpCardTitle = "Custom Recovery (TWRP / OrangeFox / CWM / AOSP) Flash & Push"
    override val twrpCardDesc = "Supports all custom recoveries: TWRP family (OrangeFox, PitchBlack/PBRP, SkyHawk/SHRP, RedWolf, Pterodon, OrangeWolf), Classic (CWM, PhilZ Touch, Carliv/CTR, 4EXT, Amon_RA, RZ), and LineageOS / CyanogenMod / OmniROM / AOSP. Push & install directly or queue recovery scripts automatically."
    override val twrpSideloadActiveNotice = "⚠️ Target is currently in ADB Sideload mode; Direct Recovery Install & ADB Push are disabled until Sideload exits. Send your ZIP using the 'ADB Sideload' card above or cancel Sideload on the phone."
    override val twrpPickZipBtn = "Select Flashable (.zip / Magisk .apk)"
    override val twrpDirectFlashBtn = "Push & Install in Custom Recovery"
    override val twrpFlashDone: (String) -> String = { name -> "$name pushed & installed in Custom Recovery ✅" }
    override val twrpStartSideloadBtn = "Enter Sideload"
    override val twrpCancelSideloadBtn = "Cancel Sideload"
    override val twrpCancelSideloadDone = "Sideload exit signal sent to recovery"
    override val twrpWipeCacheBtn = "Wipe Cache / Dalvik"
    override val twrpWipeCacheDone = "Cache & Dalvik wiped in Custom Recovery"
    override val adbPushTitle = "Push Any File to Target Storage (ADB Push / Sync)"
    override val adbPushPathLabel = "Target remote path"
    override val adbPushPickBtn = "Select Source File"
    override val adbPushSendBtn = "Send File (ADB Push)"
    override val adbPushDone: (String) -> String = { path -> "File pushed to $path ✅" }
    override val adbInstallApkBtn = "Direct Install APK on Target (pm install)"
    override val adbInstallApkDone: (String) -> String = { name -> "APK $name installed on target ✅" }
    override val recoveryBackupCardTitle = "Recovery Partition Backup & Restore (.img)"
    override val recoveryBackupCardDesc = "Back up the target phone's recovery partition directly over OTG (works in TWRP, OrangeFox, CWM, PhilZ, LineageOS recovery, or Rooted ADB), and restore any saved recovery.img via ADB or Fastboot/FastbootD."
    override val recoveryBackupStartBtn = "Backup Recovery (.img)"
    override val recoveryBackupDoneMsg: (String) -> String = { name -> "Recovery backup saved to $name ✅" }
    override val recoveryRestorePickBtn = "Select Recovery Image (.img)"
    override val recoveryRestoreStartBtn = "Restore Recovery (.img)"
    override val recoveryRestoreDoneMsg: (String) -> String = { name -> "$name restored to recovery partition ✅" }
    override val recoveryRestoreConfirmTitle = "Confirm Recovery Partition Restore"
    override val recoveryRestoreConfirmBody: (String) -> String = { name ->
        "This will overwrite the target device's recovery partition with '$name'.\n\n• Make sure this .img matches the exact target phone model.\n• Flashing an incompatible recovery image can prevent booting into recovery."
    }
    override val recoveryRestoreConfirmBtn = "Confirm & Restore"
    override val fastbootCardTitle = "Fastboot Flasher (Pixel, Xiaomi, OnePlus...)"
    override val fastbootPartLabel = "Partition name (e.g. boot, recovery, vbmeta)"
    override val fastbootPickImg = "Select Image File (.img)"
    override val fastbootFlashBtn = "Flash Partition"
    override val fastbootRebootBtn = "Reboot"
    override val fastbootFlashDone: (String) -> String = { p -> "Partition $p flashed successfully" }
    override val fastbootOemSectionTitle = "Official Bootloader / OEM Unlocking"
    override val fastbootOemSectionDesc = "Requires the device owner to first enable 'OEM unlocking' in Developer options. Automatically falls back to 'oem unlock' / 'oem unlock-go' on legacy MediaTek LK bootloaders (kernel=lk). Official unlock performs a factory data wipe."
    override val fastbootCheckUnlockBtn = "Check Lock Status (Auto)"
    override val fastbootUnlockBtn = "Unlock (Auto / flashing)"
    override val fastbootLockBtn = "Re-Lock (Auto / flashing)"
    override val fastbootOemConfirmTitle = "Confirm Official Bootloader Command"
    override val fastbootOemUnlockConfirmBody = "This sends 'fastboot flashing unlock' (with automatic fallback to 'oem unlock' / 'oem unlock-go' for legacy MediaTek LK bootloaders).\n\n• 'OEM unlocking' must already be enabled by the owner in Developer options.\n• Confirming on the target screen wipes all user data (factory reset)."
    override val fastbootOemLockConfirmBody = "This sends 'fastboot flashing lock' (with automatic fallback to 'oem lock' for legacy MediaTek LK bootloaders).\n\n• Only re-lock with stock signed firmware; locking with custom images may cause a bootloop and wipes user data."
    override val fastbootOemConfirmBtn = "Send Command"
    override val fastbootInspectBtn = "Inspect Vars (getvar)"
    override val fastbootFastbootdBtn = "Fastbootd"
    override val fastbootSlotABtn = "Slot A"
    override val fastbootSlotBBtn = "Slot B"
    override val fastbootProtectedConfirmTitle = "Protected / Critical Partition Guard"
    override val fastbootProtectedConfirmBody: (String) -> String = { p ->
        "⚠️ Partition '$p' is a critical calibration, identity, or userdata partition (IMEI / EFS / NVRAM / Persist / FRP / Userdata).\n\nFlashing the wrong image to '$p' can erase cellular baseband calibration or user data. Are you sure you want to proceed?"
    }
    override val fastbootProtectedConfirmBtn = "Confirm & Flash"
    override val fastbootRecoveryBtn = "Recovery"
    override val fastbootBootloaderBtn = "Bootloader"
    override val fastbootEdlBtn = "EDL (9008)"
    override val edlConfirmTitle = "Enter Qualcomm EDL Mode (9008)"
    override val edlConfirmBody = "This sends the command to enter Qualcomm Emergency Download (EDL / QDLoader 9008) mode.\n\n• The target phone screen will turn completely black.\n• To exit EDL if needed, hold the Power button for 10–15 seconds.\n• Note: Newer Qualcomm/Xiaomi bootloaders may block software EDL unless the bootloader is unlocked or hardware test points are used."
    override val edlConfirmBtn = "Enter EDL"
    override val samCscCardTitle = "Samsung OTG CSC Changer & Modem Info (USB AT)"
    override val samCscCardDesc = "Inspect device firmware & active CSC or switch region CSC directly over Samsung CDC-ACM USB Modem (no Root or PC needed) across Multi-CSC firmwares (e.g. KSA, XSG, THR, EUR, BTU). Connect target phone powered ON and screen unlocked."
    override val samCscCodeLabel = "Target 3-letter CSC code (e.g. XSG, KSA, THR, INS)"
    override val samCscReadInfoBtn = "Read Info & CSC"
    override val samCscChangeBtn = "Change CSC (OTG)"
    override val samCscRebootBtn = "Reboot (AT+CFUN=1,1)"
    override val samCscChangedMsg: (String) -> String = { csc -> "CSC changed to '$csc' ✅ (reboot target device to apply fully)" }
    override val samCscConfirmTitle = "Confirm Samsung CSC Region Change"
    override val samCscConfirmBody: (String) -> String = { csc ->
        "This sends AT+SWATD=0 and AT+PRECONFG=2,$csc to the Samsung USB Modem.\n\n• '$csc' must exist inside the installed Multi-CSC firmware package.\n• Some Samsung devices perform an automatic carrier/CSC reconfiguration or require a reboot afterward."
    }
    override val magiskCardTitle = "Magisk Root Toolkit (Official GitHub, APK → ZIP & Sideload)"
    override val magiskCardDesc = "Magisk is an open-source root management suite supporting root permissions, modules, and Zygisk. Download the latest official release from GitHub; usually the official .apk itself can be flashed directly in TWRP / ADB Sideload (convert to .zip only if needed, or flash patched boot/init_boot via Fastboot)."
    override val magiskDownloadBtn = "Get Latest Official Magisk (GitHub)"
    override val magiskConvertBtn = "Convert Magisk.apk to Flashable .zip"
    override val magiskConvertNote = "💡 Tip: Usually you do NOT need to convert Magisk.apk to .zip — keeping it as .apk works directly in TWRP, OrangeFox, PBRP, and modern ADB Sideload. Convert to .zip for classic recoveries (CWM / PhilZ / Carliv / AOSP) that only show or flash .zip files."
    override val magiskConvertDone: (String) -> String = { name -> "Flashable $name saved successfully" }
    override val magiskInvalidApkError = "Selected file is not a valid APK/ZIP archive (missing PK signature)."
    override val sideloadTitle = "Custom Recovery Flash (ADB Sideload)"
    override val sideloadReadyTitle = "ADB Sideload Mode Active — Ready to Flash"
    override val sideloadAutoSyncedNote: (String) -> String = { name -> "Auto-loaded '$name' for ADB Sideload ✅" }
    override val adbToolsCollapsedInSideloadTitle: (Boolean) -> String = { open ->
        if (open) "Hide Other Tools (Disabled in Sideload Mode)"
        else "Show Other ADB / Custom Recovery & Fastboot Tools (Disabled in Sideload)"
    }
    override val sideloadPickZip = "Select Flashable (.zip / .apk) for Sideload"
    override val sideloadFlashBtn = "Flash via ADB Sideload"
    override val sideloadDoneMsg = "ADB Sideload completed successfully"
    override val guide1Title = "1. Correct OTG Cable Direction (Critical)"
    override val guide1Host = "• Host Phone (sending firmware files): Plug the OTG adapter end into THIS phone."
    override val guide1Target = "• Target Phone (receiving firmware): Plug the regular USB charging cable end into THIS phone."
    override val guide1Note = "Note: Plugging the OTG adapter into the target phone instead of the host phone will prevent USB detection."
    override val guideDevTitle = "2. Enable Developer Options & USB Debugging"
    override val guideDevBody = "• For ADB features (1-click reboot to Download/Fastboot/Recovery or Shell), enabling Developer Options and USB Debugging in the target phone's Settings is required.\n" +
        "• For direct Download Mode flashing it is not strictly required once already in Download Mode, but it is strongly recommended to enable both beforehand so you can reboot via ADB or check OEM Unlocking if needed."
    override val guideDevToggleTitle = "Don't know how to enable Developer Options & USB Debugging?"
    override val guideDevToggleSubtitle = "Tap here to expand the step-by-step tutorial"
    override val guideDevSteps = "1) Open Settings on the target phone and scroll down to 'About phone'.\n" +
        "2) Tap 'Software information' (on some phones Build number is directly inside About phone).\n" +
        "3) Tap 'Build number' 7 times in a row until 'Developer mode has been turned on' appears (enter your PIN/pattern if prompted).\n" +
        "4) Return to the main Settings screen — a new 'Developer options' menu now appears at the bottom. Open it.\n" +
        "5) Switch ON 'USB debugging' and confirm OK.\n" +
        "6) When connecting via OTG for ADB, tap 'Allow' on the 'Allow USB debugging?' dialog on the target phone."
    override val guide2Title = "3. Tips for Micro-USB Hosts & Legacy Targets"
    override val guide2Body = "• Some Micro-USB host phones (e.g. SM-G610F / J7 Prime) supply lower USB OTG power than USB Type-C hosts (e.g. SM-A137F). If the target device is not detected:\n" +
        "  1) Keep host battery above 50%.\n" +
        "  2) Ensure OTG Connection is enabled in host Settings.\n" +
        "  3) Use a quality OTG adapter (or a powered Y-OTG cable).\n" +
        "• For legacy v2 targets (such as GT-N7100 / Note 2), the engine automatically switches to safe 8 MB sequences and clears USB endpoint halts."
    override val guide3Title = "4. Flashing 5-File, Wireless & Multi-Device (Download Mode)"
    override val guide3Body = "1) Power off the target device and boot into Download Mode. Press Volume Up (Continue) so 'Downloading...' appears (or for Galaxy Watch, enter Wireless Download Mode, join its Wi-Fi AP, and connect to 192.168.49.1:13579).\n" +
        "2) Connect the OTG cable using the direction in Step 1, then tap 'Scan & Connect' to read the PIT table. When multiple Download Mode devices are attached via a USB hub, 'Flash All USB Targets' becomes available.\n" +
        "3) Select BL, AP, CP, CSC, and optional UMS (USERDATA) files. HOME_CSC preserves user data, while regular CSC or 'Erase Userdata' performs a factory wipe.\n" +
        "4) Advanced features: 1MB Enhanced Speed (Loke v3+), automatic .tar.md5 checksum validation, individual partition & Real A/B slot selection (A55/S25), TFlash SD card mode, manual/CSC-auto PIT Re-Partition, and 4 post-flash actions (Reboot, Redownload, Shutdown, Stay).\n" +
        "5) Never unplug until PASS! appears. If a flash fails midway, force-reboot the target device (Volume Down + Power for 7s) and re-enter 'Downloading...' before retrying."
    override val guide4Title = "5. ADB, Fastboot & OEM Unlocking Guide"
    override val guide4Body = "• ADB: Enable USB Debugging on the target phone, connect via OTG, and tap 'Allow USB Debugging' on the target screen. You can then restart normally or reboot straight into Download Mode, Fastboot, Recovery, Qualcomm EDL (9008), or Safe Mode.\n" +
        "• Fastboot: Boot the target into Fastboot mode, enter the target partition (e.g. boot or recovery), pick the .img file, and flash. Use 'Inspect Vars' to inspect product/slot/fastbootd status and quick buttons for Fastbootd, Recovery, Bootloader, EDL, and Slot A/B.\n" +
        "• Samsung OTG CSC Changer: Connect a powered-on Samsung phone via OTG (CDC-ACM Modem is detected automatically) and use the Samsung CSC card in the ADB tab to read device info or switch CSC.\n" +
        "• Official OEM Unlocking: On the target phone go to Settings → Developer options and switch ON 'OEM unlocking' with your PIN/password, then reboot to Fastboot and use 'Check Lock Status' or 'flashing unlock' (confirm on the target phone; Android automatically factory-resets user data for security)."
    override val guide5Title = "6. Magisk Root Guide (APK → ZIP, ADB Sideload & Fastboot)"
    override val guide5Body = "• About Magisk: Open-source root manager supporting root permissions, Magisk modules, and Zygisk (github.com/topjohnwu/Magisk).\n" +
        "• Important: Simply installing the Magisk APK does NOT root the phone. Your target bootloader must be unlocked, and installation depends on your device/recovery.\n" +
        "• Method 1 (Custom Recovery e.g. TWRP / OrangeFox):\n" +
        "  1) Tap 'Get Latest Official Magisk (GitHub)' in the ADB tab to download the latest Magisk-vXX.X.apk.\n" +
        "  2) 💡 Important Tip: Usually you do NOT need to convert Magisk from .apk to .zip — keeping it as .apk is already enough for flashing in TWRP, OrangeFox, and ADB Sideload. Only convert to .zip if an older recovery cannot list .apk files.\n" +
        "  3) Boot the target phone into Custom Recovery and flash the .apk (or converted .zip) directly via 'Direct TWRP Install' or 'ADB Sideload' inside this app.\n" +
        "• Method 2 (No Custom Recovery — Modern Android via Fastboot):\n" +
        "  Patch your stock boot.img (or init_boot.img on Android 13+) inside the Magisk app, then flash magisk_patched.img to 'boot' or 'init_boot' in the Fastboot section above.\n" +
        "⚠️ Warning: Rooting may break banking/Play Integrity apps or cause boot issues if the wrong image is flashed. Always back up important data first."
    override val guideFullDlToggleTitle = "Complete OTG Download Mode Reference Guide (Files, A/B, Pitfalls & FAQ)"
    override val guideFullDlToggleSubtitle = "Comprehensive manual — tap to expand or collapse all sections"
    override val guideFullDlSections = "[ 1. Requirements & Hardware Limitations (Host & Target) ]\n" +
        "• Host Device: Must support Android USB Host (OTG) hardware (FEATURE_USB_HOST on Android 5.0+).\n" +
        "• Non-standard hosts such as Android TV boxes or some Chromebooks may restrict low-level UsbManager access or supply insufficient OTG power.\n" +
        "• True A/B Samsung Devices (e.g., Galaxy A55, S25 series): These have A/B slots; verify 'Auto', 'Slot A', 'Slot B', or 'Both' carefully under Advanced Options.\n" +
        "• Always verify that your firmware archive matches the exact target Model Number (e.g., SM-A137F) and Bootloader Binary revision (U/S bit) before downloading or flashing.\n\n" +
        "[ 2. Understanding Samsung 5-File Firmware Slots ]\n" +
        "• BL (Bootloader): Low-level bootloader & early boot images (sboot, param, up_param).\n" +
        "• AP (System & Kernel): Largest archive containing boot.img, init_boot, recovery, super.img (system/vendor/product), and kernel.\n" +
        "• CP (Modem / Baseband): Cellular radio firmware responsible for signal, calls, and 4G/5G.\n" +
        "• CSC vs HOME_CSC (Critical Difference):\n" +
        "  – CSC_...: Carrier/region config plus factory reset & PIT table; wipes user data cleanly (recommended for bootloops or region switches).\n" +
        "  – HOME_CSC_...: Updates firmware while preserving existing apps and user data.\n" +
        "• UMS / USERDATA: Optional carrier or custom userdata packages.\n\n" +
        "[ 3. Preparation & Background Stability ]\n" +
        "• Keep both host and target batteries above 50% before flashing large AP packages.\n" +
        "• Set battery optimization for this app to 'Unrestricted' on the host phone so Android does not suspend multi-gigabyte USB transfers (the app also keeps screen awake and runs a Foreground Service).\n" +
        "• Avoid moving the OTG adapter or using loose cables during flashing.\n\n" +
        "[ 4. Step-by-Step OTG Download Mode Flow ]\n" +
        "1) Power off the target phone completely.\n" +
        "2) Hold Volume Up + Volume Down together while plugging the USB cable into the target phone (older Home-button models: Home + Volume Down + Power).\n" +
        "3) On the teal warning screen, press Volume Up once (Continue) until 'Downloading...' is shown.\n" +
        "4) Tap 'Scan & Connect' and grant Android USB Host permission until 'Added!' appears.\n" +
        "5) Load your BL/AP/CP/CSC slots (keep MD5 Checksum enabled to detect corrupted downloads).\n" +
        "6) Tap 'Start Flash' and wait until PASS! appears.\n" +
        "• Quick Exit Tip (Empty Slots): You can leave all firmware slots empty and tap Reboot, Redownload, or Shutdown anytime to cleanly exit Download Mode.\n\n" +
        "[ 5. Advanced Features (Speed, PIT, Partition Filter, Hub & Wireless) ]\n" +
        "• Enhanced Speed (1MB packets on Loke v3+): Dramatically speeds up large AP flashes and automatically falls back to 128KB if unsupported.\n" +
        "• Re-Partition (manual PIT or auto from regular CSC) & TFlash (SD-card target on compatible bootloaders).\n" +
        "• Inspect & Select Partitions: Cherry-pick individual partitions (e.g., boot or recovery only) from any .tar/.tar.md5 package.\n" +
        "• Concurrent Multi-Target USB Hub flashing and Wireless Download Mode (Wi-Fi TCP 13579 for Galaxy Watch).\n\n" +
        "[ 6. Troubleshooting & FAQ ]\n" +
        "• Device not detected? Check OTG adapter direction (OTG end in Host only), clean ports, and enable 'OTG Connection' in Host Settings (Xiaomi/Oppo/Vivo/Realme).\n" +
        "• Samsung 0x04E8:0x6860 ADB port locked (cfg=2)? If target is in TWRP, tap Mount → 'Disable MTP'; if in normal Android, switch USB mode from File Transfer to PTP or MIDI.\n" +
        "• Using a USB Flash Drive or USB Hub? Use 'Browse USB Flash / Folder (SAF)' to pick your USB drive directly and auto-load BL/AP/CP/CSC or ZIP/IMG files.\n" +
        "• Target screen says 'SW REV. CHECK FAIL'? Your firmware binary revision (5th char from end) is older than what is installed; Samsung blocks bootloader downgrades—flash equal or newer binary.\n" +
        "• KG State / RMM / Prenormal? Only official stock signed firmware matching the model can be flashed.\n" +
        "• Stuck on SetupConnection or mid-transfer? Force reboot the target phone (Volume Down + Power for 7–10s), re-enter 'Downloading...', disable Enhanced Speed 1MB if needed, and retry."
    override val logsTitle: (Int) -> String = { n -> "Live USB Hardware Logs ($n)" }
    override val copyBtn = "Copy"
    override val clearBtn = "Clear"
    override val logsCopiedMsg = "Logs copied to clipboard"
    override val bugReportBtn = "Send Bug / Logs"
    override val bugReportDialogTitle = "Send Bug Report & USB Logs to Developer"
    override val bugReportAutoSpecsTitle = "Auto-Detected Host & Target Specs (Included in Report):"
    override val bugReportDescLabel = "Describe the issue (optional — device specs auto-attached)"
    override val bugReportDescHint = "Briefly describe what happened (phone model, OS, ABI, USB & logs are attached automatically)..."
    override val bugReportSendEmailBtn = "Send via Email"
    override val bugReportCopyBtn = "Copy Full Report"
    override val bugReportGithubBtn = "Open GitHub Issue"
    override val bugReportCopiedMsg = "Full diagnostic report copied to clipboard"
    override val hostSpecsCardTitle = "Auto-Detected Host & USB Device Specs"
    override val hostSpecsCopyBtn = "Copy Device & USB Specs"
    override val hostSpecsCopiedMsg = "Full host & connected USB device specs copied to clipboard"
    override val settingsCardTitle = "Language Settings / تنظیمات زبان"
    override val settingsLangLabel = "Choose interface language:"
    override val updateCardTitle = "App Updates (Non-Intrusive & Optional)"
    override val updateCheckBtn = "Check for Updates"
    override val updateCheckingMsg = "Checking latest GitHub release..."
    override val updateUpToDateMsg: (String) -> String = { v -> "You are already on the latest version ($v) ✅" }
    override val updateAvailableMsg: (String) -> String = { v -> "New version $v is available!" }
    override val updateCheckFailedMsg: (String) -> String = { err -> "Could not check updates ($err)" }
    override val updateMarketNote = "Zero forced popups or overlays are shown; you can always update from GitHub or any other Android app market/store you installed from."
    override val updateOpenReleaseBtn = "Open New Release on GitHub"
    override val updateAutoCheckLabel = "Quiet background check in Settings"
    override val updateAutoCheckHint = "Updates the status inside Settings only — never interrupts you with popups."
    override val aboutTitle = "OTG FlashTool"
    override val aboutVersionLine: (String) -> String = { v -> "Version $v · Open-Source Mobile-to-Mobile USB Flasher" }
    override val aboutDesc = "Built with Kotlin & Jetpack Compose for direct communication with an external target device via official Android USB Host API (Download Mode v2/v3, Wireless TCP 13579, ADB, Custom Recovery & Fastboot) with built-in Samsung and universal OEM USB drivers."
    override val githubCardTitle = "Source Code & APK Updates (GitHub)"
    override val githubOpenRepo = "GitHub Repo"
    override val githubOpenReleases = "APK Releases"
    override val socialCardTitle = "Follow Us & Community (Teniment)"
    override val socialCardSubtitle = "Follow our official channels for tutorials, updates, and apps:"
    override val contactEmailLabel = "Developer & Support Email:"
    override val contactEmailCopied = "Email copied to clipboard"
    override val complianceCardTitle = "Security, Google Play & F-Droid Compliance"
    override val complianceBody = "• Uses official Android USB Host API (UsbManager) for mobile-to-mobile OTG flashing with zero mandatory Root requirement — optional Root tools run strictly when user opts in.\n" +
        "• INTERNET permission is used only for local Wi-Fi TCP 13579 Wireless Download Mode and optional, non-intrusive GitHub Releases checks — zero ads, zero trackers.\n" +
        "• Bug reports and logs are 100% user-initiated via Email or clipboard — nothing is ever uploaded silently.\n" +
        "• Uses Storage Access Framework (SAF / ACTION_OPEN_DOCUMENT) — no MANAGE_EXTERNAL_STORAGE permission.\n" +
        "• Runs an Android Foreground Service (dataSync) with live progress notification to prevent mid-flash termination."
    override val showDisclaimerAgain = "Review Safety Warning & Disclaimer"
    override val crashDialogTitle = "Previous Crash Log Detected"
    override val crashDialogSubtitle = "The app closed unexpectedly on its last run. Full diagnostic details were captured for troubleshooting:"
    override val crashCopyBtn = "Copy Crash Log"
    override val crashSendBugBtn = "Send Bug Report"
    override val crashCopiedMsg = "Crash stacktrace copied to clipboard"


}
