# IzzyOnDroid Preparation & Submission Checklist — OTG FlashTool (`v4.4.2`)

## 1. Repository Verification Status

| Requirement | Status | Details |
| :--- | :--- | :--- |
| **License** | ✅ Ready | `MIT` (`LICENSE` and `android-native/LICENSE`) |
| **Public Source Code** | ✅ Ready | `https://github.com/MasterTeniment/otg-flasher-v4` *(note: older `otg-flasher` is deprecated)* |
| **Unique Package ID** | ✅ Ready | `com.otgflashtool.app` |
| **Ads / Trackers / GMS / Firebase** | ✅ Ready | None found in `android-native/` (100% FOSS dependencies; `dependenciesInfo` disabled; `usesCleartextTraffic="false"`; `autoCheckUpdates` defaults to `false`) |
| **Fastlane Metadata** | ✅ Ready (screenshots missing) | Standard path `fastlane/metadata/android/{en-US,fa-IR}/` (synced with `android-native/fastlane/metadata/android/`) with `title.txt`, `short_description.txt`, updated `full_description.txt`, 512×512 `icon.png`, and changelogs `10.txt`–`61.txt` |
| **GitHub Release APK** | ✅ Automated & Immutable | `.github/workflows/build-android-apk.yml` publishes immutable `OTGFlashTool-v4.4.2.apk` on `v*` tags only (requires permanent production keystore secrets) |
| **Permanent Release Keystore** | ⚠️ Manual Setup Needed | Configure `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` in GitHub Secrets before pushing tag `v4.4.2` |
| **APK Size ≤ 30 MB** | ⚠️ Check on Release | Check exact byte size of `OTGFlashTool-v4.4.2.apk` on GitHub Releases (`v4.4.1` was ~11.61 MB) |
| **Real App Screenshots** | ⚠️ Missing | Add real device screenshots to `fastlane/metadata/android/en-US/images/phoneScreenshots/` (`1.png`, `2.png`, ...) and `fa-IR/images/phoneScreenshots/` |
| **LLM / AI-Generated Code Policy** | ❌ Blocker (Must Disclose Honestly) | IzzyOnDroid prohibits LLM-generated / vibe-coded source code. Because parts of the Kotlin source were written/modified using AI, **do NOT claim the codebase is 100% human-written** when submitting. |

## 2. Important Correction About Fastlane Path
IzzyOnDroid and F-Droid use the standard Fastlane path:
```text
fastlane/
└── metadata/
    └── android/
        ├── en-US/
        │   ├── title.txt
        │   ├── short_description.txt
        │   ├── full_description.txt
        │   ├── changelogs/
        │   │   └── 60.txt
        │   └── images/
        │       ├── icon.png
        │       └── phoneScreenshots/  <-- add real device screenshots here
        └── fa-IR/
            ├── title.txt
            ├── short_description.txt
            ├── full_description.txt
            ├── changelogs/
            │   └── 60.txt
            └── images/
                └── icon.png
```
This structure already exists in both `/fastlane/metadata/android/` and `/android-native/fastlane/metadata/android/`. Do **not** duplicate it under `fastlane/metadata/com.otgflashtool.app/`.

## 3. Codeberg Issue Draft (For Reference Only — Complete Honest Review First)

Submit via **Codeberg Issue Tracker** (not a PR): `https://codeberg.org/IzzyOnDroid/repo/issues/new`

```markdown
**App name:** OTG FlashTool
**Package name:** com.otgflashtool.app
**Source code:** https://github.com/MasterTeniment/otg-flasher-v4
**License:** MIT
**Fastlane metadata:** https://github.com/MasterTeniment/otg-flasher-v4/tree/main/fastlane/metadata/android

**Description:**
OTG FlashTool is a free and open-source native Android application (Kotlin + Jetpack Compose) for firmware flashing, partition inspection, and ADB/Fastboot operations over USB OTG without a PC.

Features include:
- No-root Samsung Download Mode v2/v3 flashing & PIT inspection via USB OTG
- ADB, Recovery/Sideload, Fastboot, and OTG Change CSC tools
- Read-only Security Status & Rollback Compatibility Inspector
- Custom OEM UI / ROM / Recovery Finder & offline Linux servicing utilities
- Zero ads, zero trackers, zero GMS/Firebase dependencies

**Developer:** Teniment
**Latest release:** [INSERT https://github.com/MasterTeniment/otg-flasher-v4/releases/tag/v4.4.1]
**Direct APK URL:** [INSERT direct .apk download URL from Release]
**APK size:** [INSERT exact MB size from Release asset — must be <= 30 MB]
**AI/LLM disclosure:** [DISCLOSE HONESTLY — IzzyOnDroid forbids LLM-generated source code; only submit if the codebase complies with their current policy]
```
