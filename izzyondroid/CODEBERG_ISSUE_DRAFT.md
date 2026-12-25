# Codeberg Issue Draft — IzzyOnDroid (`IzzyOnDroid/repodata`)

> **Important before submitting:**
> 1. Configure a permanent private release keystore in GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) so the APK is no longer signed with the temporary CI fallback keystore.
> 2. Add real device screenshots under `fastlane/metadata/android/en-US/images/phoneScreenshots/` and `fa-IR/images/phoneScreenshots/`.
> 3. Keep the **AI / LLM Disclosure** section completely honest — IzzyOnDroid prohibits LLM-generated / vibe-coded source code.

Submit at: `https://codeberg.org/IzzyOnDroid/repodata/issues/new`

---

### Title
`Add OTG FlashTool (com.otgflashtool.app)`

### Body
```markdown
- **App name:** OTG FlashTool
- **Package name:** `com.otgflashtool.app`
- **Source code:** https://github.com/MasterTeniment/otg-flasher-v4
- **License:** MIT
- **Developer:** Teniment (I am the developer)
- **Fastlane metadata:** https://github.com/MasterTeniment/otg-flasher-v4/tree/main/fastlane/metadata/android
- **Latest release:** https://github.com/MasterTeniment/otg-flasher-v4/releases/tag/v4.4.1
- **APK download:** https://github.com/MasterTeniment/otg-flasher-v4/releases/download/v4.4.1/OTGFlashTool-v4.4.1.apk
- **APK size:** ~11.61 MB (under the 30 MB limit)

### Description
OTG FlashTool is a free and open-source native Android application (Kotlin + Jetpack Compose) for mobile-to-mobile firmware flashing, PIT partition inspection, ADB/Fastboot operations, and authorized device servicing over USB OTG — without a PC.

- Zero ads, zero trackers, zero Google Play Services / Firebase dependencies
- `usesCleartextTraffic="false"`, `allowBackup="false"`, `dependenciesInfo` disabled
- No `MANAGE_EXTERNAL_STORAGE` or `REQUEST_INSTALL_PACKAGES` (uses SAF & official USB Host API)
- Optional Root-tab utilities strictly require user-granted `su` or Shizuku Root

### AI / LLM Code Disclosure
[EDIT HONESTLY BEFORE POSTING: Clearly state how much of the Kotlin/Compose source code was generated or edited with AI tools (e.g., Google AI Studio / Gemini) so maintainers can evaluate compliance with IzzyOnDroid's current AI policy.]

### Notes
- The older `MasterTeniment/otg-flasher` repository is deprecated and redirects to `MasterTeniment/otg-flasher-v4`.
- The Gradle project is located inside `android-native/` (root files `src/`, `package.json`, and `vite.config.ts` are the companion web exporter/preview and are not compiled into the APK).
- Signing key: [CONFIRM after configuring your permanent private release keystore in GitHub Secrets.]
```
