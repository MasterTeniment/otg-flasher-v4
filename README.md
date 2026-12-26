<div align="center">

# OTG FlashTool — Mobile-to-Mobile USB Firmware Flasher 📱⚡

<br/>

[![Download Latest APK](https://img.shields.io/github/v/release/MasterTeniment/otg-flasher-v4?include_prereleases&label=Download%20APK&color=2563EB)](https://github.com/MasterTeniment/otg-flasher-v4/releases)
[![Get it on Obtainium](https://img.shields.io/badge/Obtainium-Auto%20Updates-6C5CE7?logo=android&logoColor=white)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.otgflashtool.app%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMasterTeniment%2Fotg-flasher-v4%22%2C%22author%22%3A%22MasterTeniment%22%2C%22name%22%3A%22OTG%20FlashTool%22%2C%22preferredApkIndex%22%3A0%7D)
[![Open in GitHub Codespaces](https://github.com/codespaces/badge.svg)](https://github.com/codespaces/new?hide_repo_select=true&ref=main&repo=MasterTeniment/otg-flasher-v4)
[![Android](https://img.shields.io/badge/Android-5.0%2B%20(API%2021%E2%80%9334)-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B.svg)](LICENSE)

</div>

---

**OTG FlashTool** (`com.otgflashtool.app`) is an independent, open-source native Android utility built with **Kotlin** and **Jetpack Compose** that lets you flash firmware packages, inspect PIT partition tables, and execute **ADB / Fastboot** commands on a second Android device directly over a **USB OTG cable** — eliminating the need for a PC.

> **Note:** This is the actively maintained repository (current version **v4.4.2**). The older [`otg-flasher`](https://github.com/MasterTeniment/otg-flasher) repository is no longer updated.
>
> **Automatic Updates:** Import [`obtainium/otg-flasher-v4.json`](obtainium/otg-flasher-v4.json) (or tap the **Obtainium** badge above), or add the self-hosted F-Droid repository URL (`https://masterteniment.github.io/otg-flasher-v4/fdroid/repo`, once GitHub Pages is enabled in repository Settings) to **F-Droid / Droid-ify / Neo Store**.

### ✨ Features
* **PC-Free Flashing:** Flash firmware directly from one Android device to another via USB OTG.
* **No Root Required for Flashing:** Firmware flashing, ADB / Fastboot, OTG Change CSC, read-only `build.prop` inspection, and SAF Patch File Finder operate exclusively through official Android APIs (`android.hardware.usb` & SAF) with zero changes to the host OS. Optional advanced tools inside the **Root** tab require `su` or Shizuku Root (`uid=0`).
* **4-File Package Support (Download Mode v2 & v3):** Supports **BL**, **AP**, **CP**, and **CSC / HOME_CSC** slots (`.tar`, `.tar.md5`, `.lz4`, `.img`, `.bin`) plus automatic **PIT** reading.
* **ADB & Fastboot Included:** One-tap reboot to Download Mode, Fastboot, or Recovery, interactive ADB Shell, and direct Fastboot `.img` partition flashing.
* **Samsung CSC, Patch Finder & `build.prop` Suite:** No-root Change CSC for a second phone (via OTG ADB / Shizuku / AT Modem), plus **Root-tab** tools for local/rooted Samsung Change CSC (with automatic EFS backup & `resetprop`), categorized **Patch File Finder** (SAF folder scan + optional Root deep scan), and **`build.prop` Inspector & Editor** (read/export without root; `resetprop`, systemless module, and legacy RW edit with root).
* **Xiaomi / Redmi / POCO & MediaTek Support:** Protocol support for Xiaomi/Redmi/POCO and legacy **MediaTek LK** bootloader unlock fallback in Fastboot.
* **Dynamic USB Driver Registry & Core Updater:** Updatable device-recognition rules and JSON core definitions (`driver-cores.json`) for better device detection and protocol fallback.
* **Safe File Selection (SAF):** Uses Android's native Storage Access Framework (`ACTION_OPEN_DOCUMENT` / `ACTION_OPEN_DOCUMENT_TREE`) without requesting `MANAGE_EXTERNAL_STORAGE`.
* **Foreground Service Protection:** Runs a `dataSync` Foreground Service with live progress notification and `WakeLock` to prevent interruptions mid-flash.
* **Multilingual App UI (14 Languages):** First-launch language selector with instant `LTR` / `RTL` switching anytime inside Settings (Persian, English, Arabic, Turkish, Chinese, Russian, Spanish, French, German, Portuguese, Hindi, Indonesian, Japanese, and Korean).

### 📋 Prerequisites
1. **Host Device:** An Android phone/tablet (**Android 5.0+**) with **USB OTG Host** support and at least **40–50% battery**.
2. **Target Device:** An Android device booted into **Download Mode**, **Fastboot**, or with **USB Debugging** enabled (for ADB).
3. **Hardware:** A reliable **USB OTG adapter** + standard USB charging/data cable (or Type-C to Type-C OTG cable).
4. **Firmware:** Valid firmware files saved locally on the host device (this app does not host or distribute any firmware files).

### 🔌 Correct OTG Cable Direction
* **Host Phone** (sending the firmware files): Plug the **OTG Adapter** end into this phone.
* **Target Phone** (receiving the firmware): Plug the **regular USB charging cable** end into this phone.

> **Tip:** It is recommended to enable **Developer Options** and **USB Debugging** on the target phone beforehand (mandatory for ADB; recommended for Download Mode). A step-by-step expandable tutorial is built into the app's **Guide** tab.

### 🚀 How to Use
1. Download the latest APK from the **[Releases](https://github.com/MasterTeniment/otg-flasher-v4/releases)** page and install it on your **Host** device.
2. Boot your **Target** device into **Download Mode** (press Volume Up at the warning screen until `Downloading...` appears).
3. Connect both devices following the cable direction above, tap **Scan & Connect**, and approve the USB permission dialog.
4. Select your local firmware slot(s) (**BL**, **AP**, **CP**, **CSC / HOME_CSC**).
5. Verify the connection and PIT table, then tap **Start Flash**.
6. Do **not** unplug the cable until `PASS!` appears and the target device reboots automatically.

### 🛠️ Building from Source
    git clone https://github.com/MasterTeniment/otg-flasher-v4.git
    cd otg-flasher-v4/android-native
    gradle assembleDebug

### ⚠️ Disclaimer
* **Use at your own risk.** Flashing firmware carries inherent risks, including data loss, soft/hard bricking, or voiding your device warranty.
* *This project is an independent open-source utility and is not affiliated with, endorsed by, or associated with any smartphone manufacturer.*

---

<div align="center">

### 🌐 Connect with Teniment

[![YouTube](https://img.shields.io/badge/YouTube-@teniment-FF0000?style=for-the-badge&logo=youtube&logoColor=white)](https://youtube.com/@teniment?si=7e8G_RFO-C4ffA--)
[![Telegram](https://img.shields.io/badge/Telegram-@TenimentApps-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/TenimentApps)
[![Instagram](https://img.shields.io/badge/Instagram-@tenimenttech-E4405F?style=for-the-badge&logo=instagram&logoColor=white)](https://www.instagram.com/tenimenttech?fqnt=MXV6MzltMmZ6eWlyYw==)
[![Facebook](https://img.shields.io/badge/Facebook-Teniment-1877F2?style=for-the-badge&logo=facebook&logoColor=white)](https://www.facebook.com/share/1A6BybCG6b/)

</div>

---

## 📄 License
Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for more information.
