import workflowYml from '@/.github/workflows/build-android-apk.yml?raw';
import devcontainerJson from '@/.devcontainer/devcontainer.json?raw';
import devcontainerSetupSh from '@/.devcontainer/setup.sh?raw';
import readmeMd from '@/android-native/README.md?raw';
import settingsGradleKts from '@/android-native/settings.gradle.kts?raw';
import rootBuildGradleKts from '@/android-native/build.gradle.kts?raw';
import gradleProperties from '@/android-native/gradle.properties?raw';
import gradleWrapperProperties from '@/android-native/gradle/wrapper/gradle-wrapper.properties?raw';
import driverCoresJson from '@/android-native/driver-cores.json?raw';
import appBuildGradleKts from '@/android-native/app/build.gradle.kts?raw';
import proguardRules from '@/android-native/app/proguard-rules.pro?raw';
import androidManifestXml from '@/android-native/app/src/main/AndroidManifest.xml?raw';
import deviceFilterXml from '@/android-native/app/src/main/res/xml/device_filter.xml?raw';
import stringsXml from '@/android-native/app/src/main/res/values/strings.xml?raw';
import themesXml from '@/android-native/app/src/main/res/values/themes.xml?raw';
import icLauncherXml from '@/android-native/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml?raw';
import icLauncherRoundXml from '@/android-native/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml?raw';
import icAppLauncherXml from '@/android-native/app/src/main/res/drawable/ic_app_launcher.xml?raw';
import icLauncherBgXml from '@/android-native/app/src/main/res/drawable/ic_launcher_background.xml?raw';
import icLauncherFgXml from '@/android-native/app/src/main/res/drawable/ic_launcher_foreground.xml?raw';
import mainActivityKt from '@/android-native/app/src/main/java/com/otgflashtool/app/MainActivity.kt?raw';
import appStringsKt from '@/android-native/app/src/main/java/com/otgflashtool/app/i18n/AppStrings.kt?raw';
import appStringsEnKt from '@/android-native/app/src/main/java/com/otgflashtool/app/i18n/AppStringsEn.kt?raw';
import appStringsFaKt from '@/android-native/app/src/main/java/com/otgflashtool/app/i18n/AppStringsFa.kt?raw';
import appStringsWorldAKt from '@/android-native/app/src/main/java/com/otgflashtool/app/i18n/AppStringsWorldA.kt?raw';
import appStringsWorldBKt from '@/android-native/app/src/main/java/com/otgflashtool/app/i18n/AppStringsWorldB.kt?raw';
import rootToolkitStringsKt from '@/android-native/app/src/main/java/com/otgflashtool/app/i18n/RootToolkitStrings.kt?raw';
import flashForegroundServiceKt from '@/android-native/app/src/main/java/com/otgflashtool/app/service/FlashForegroundService.kt?raw';
import driverCoreUpdaterEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/usb/DriverCoreUpdaterEngine.kt?raw';
import nativeUsbCoreKt from '@/android-native/app/src/main/java/com/otgflashtool/app/usb/NativeUsbCore.kt?raw';
import downloadModeProtocolKt from '@/android-native/app/src/main/java/com/otgflashtool/app/protocol/DownloadModeProtocol.kt?raw';
import samsungAtModemProtocolKt from '@/android-native/app/src/main/java/com/otgflashtool/app/protocol/SamsungAtModemProtocol.kt?raw';
import fastbootProtocolKt from '@/android-native/app/src/main/java/com/otgflashtool/app/protocol/FastbootProtocol.kt?raw';
import adbProtocolKt from '@/android-native/app/src/main/java/com/otgflashtool/app/protocol/AdbProtocol.kt?raw';
import huaweiHonorProtocolKt from '@/android-native/app/src/main/java/com/otgflashtool/app/protocol/HuaweiHonorProtocol.kt?raw';
import universalBrandProtocolKt from '@/android-native/app/src/main/java/com/otgflashtool/app/protocol/UniversalBrandProtocol.kt?raw';
import rootEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/root/RootEngine.kt?raw';
import shizukuServiceAidl from '@/android-native/app/src/main/aidl/com/otgflashtool/app/shizuku/IShizukuShellService.aidl?raw';
import shizukuShellUserServiceKt from '@/android-native/app/src/main/java/com/otgflashtool/app/shizuku/ShizukuShellUserService.kt?raw';
import shizukuEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/shizuku/ShizukuEngine.kt?raw';
import customRomRecoveryEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/CustomRomRecoveryEngine.kt?raw';
import repairToolkitCatalogKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/RepairToolkitCatalog.kt?raw';
import terminalEmulatorEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/TerminalEmulatorEngine.kt?raw';
import hybridRecoveryEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/HybridRecoveryEngine.kt?raw';
import payloadDumperEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/PayloadDumperEngine.kt?raw';
import chipsetUnbrickEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/ChipsetUnbrickEngine.kt?raw';
import appManagerAndKnoxEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/AppManagerAndKnoxEngine.kt?raw';
import diagnosticsAndMacrosEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/DiagnosticsAndMacrosEngine.kt?raw';
import firmwareLibraryEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/FirmwareLibraryEngine.kt?raw';
import peerLinkEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/PeerLinkEngine.kt?raw';
import multiAppToolboxEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/MultiAppToolboxEngine.kt?raw';
import stockRestoreAndPatchEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/StockRestoreAndPatchEngine.kt?raw';
import samsungCscEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/SamsungCscEngine.kt?raw';
import patchFinderEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/PatchFinderEngine.kt?raw';
import buildPropEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/BuildPropEngine.kt?raw';
import ecosystemCatalogEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/EcosystemCatalogEngine.kt?raw';
import proGuardSuiteEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/ProGuardSuiteEngine.kt?raw';
import linuxAndServiceEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/LinuxAndServiceEngine.kt?raw';
import securityAndRollbackEngineKt from '@/android-native/app/src/main/java/com/otgflashtool/app/tools/SecurityAndRollbackEngine.kt?raw';
import rootAndToolkitTabKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/RootAndToolkitTab.kt?raw';
import rootPowerToolsUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/RootPowerToolsUi.kt?raw';
import ecosystemHubUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/EcosystemHubUi.kt?raw';
import proGuardSuiteUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/ProGuardSuiteUi.kt?raw';
import linuxAndServiceUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/LinuxAndServiceUi.kt?raw';
import securityAndRollbackUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/SecurityAndRollbackUi.kt?raw';
import terminalEmulatorUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/TerminalEmulatorUi.kt?raw';
import hybridRecoveryUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/HybridRecoveryUi.kt?raw';
import proToolkitUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/ProToolkitUi.kt?raw';
import peerLinkUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/PeerLinkUi.kt?raw';
import otgMonitorAndParsersUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/OtgMonitorAndParsersUi.kt?raw';
import stockRestoreAndPatchUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/StockRestoreAndPatchUi.kt?raw';
import driverCoreUpdaterUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/DriverCoreUpdaterUi.kt?raw';
import samsungCscChangerUiKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/SamsungCscChangerUi.kt?raw';
import beginnerGuideSectionKt from '@/android-native/app/src/main/java/com/otgflashtool/app/ui/BeginnerGuideSection.kt?raw';
import appHelpersKt from '@/android-native/app/src/main/java/com/otgflashtool/app/util/AppHelpers.kt?raw';
import fastlaneEnTitle from '@/android-native/fastlane/metadata/android/en-US/title.txt?raw';
import fastlaneEnShort from '@/android-native/fastlane/metadata/android/en-US/short_description.txt?raw';
import fastlaneEnFull from '@/android-native/fastlane/metadata/android/en-US/full_description.txt?raw';
import fastlaneEnChangelog10 from '@/android-native/fastlane/metadata/android/en-US/changelogs/10.txt?raw';
import fastlaneEnChangelog11 from '@/android-native/fastlane/metadata/android/en-US/changelogs/11.txt?raw';
import fastlaneEnChangelog12 from '@/android-native/fastlane/metadata/android/en-US/changelogs/12.txt?raw';
import fastlaneEnChangelog13 from '@/android-native/fastlane/metadata/android/en-US/changelogs/13.txt?raw';
import fastlaneEnChangelog14 from '@/android-native/fastlane/metadata/android/en-US/changelogs/14.txt?raw';
import fastlaneEnChangelog15 from '@/android-native/fastlane/metadata/android/en-US/changelogs/15.txt?raw';
import fastlaneEnChangelog16 from '@/android-native/fastlane/metadata/android/en-US/changelogs/16.txt?raw';
import fastlaneEnChangelog17 from '@/android-native/fastlane/metadata/android/en-US/changelogs/17.txt?raw';
import fastlaneEnChangelog18 from '@/android-native/fastlane/metadata/android/en-US/changelogs/18.txt?raw';
import fastlaneEnChangelog19 from '@/android-native/fastlane/metadata/android/en-US/changelogs/19.txt?raw';
import fastlaneEnChangelog20 from '@/android-native/fastlane/metadata/android/en-US/changelogs/20.txt?raw';
import fastlaneEnChangelog21 from '@/android-native/fastlane/metadata/android/en-US/changelogs/21.txt?raw';
import fastlaneEnChangelog22 from '@/android-native/fastlane/metadata/android/en-US/changelogs/22.txt?raw';
import fastlaneEnChangelog23 from '@/android-native/fastlane/metadata/android/en-US/changelogs/23.txt?raw';
import fastlaneEnChangelog24 from '@/android-native/fastlane/metadata/android/en-US/changelogs/24.txt?raw';
import fastlaneEnChangelog25 from '@/android-native/fastlane/metadata/android/en-US/changelogs/25.txt?raw';
import fastlaneEnChangelog26 from '@/android-native/fastlane/metadata/android/en-US/changelogs/26.txt?raw';
import fastlaneEnChangelog27 from '@/android-native/fastlane/metadata/android/en-US/changelogs/27.txt?raw';
import fastlaneEnChangelog28 from '@/android-native/fastlane/metadata/android/en-US/changelogs/28.txt?raw';
import fastlaneEnChangelog29 from '@/android-native/fastlane/metadata/android/en-US/changelogs/29.txt?raw';
import fastlaneEnChangelog30 from '@/android-native/fastlane/metadata/android/en-US/changelogs/30.txt?raw';
import fastlaneEnChangelog31 from '@/android-native/fastlane/metadata/android/en-US/changelogs/31.txt?raw';
import fastlaneEnChangelog32 from '@/android-native/fastlane/metadata/android/en-US/changelogs/32.txt?raw';
import fastlaneEnChangelog33 from '@/android-native/fastlane/metadata/android/en-US/changelogs/33.txt?raw';
import fastlaneEnChangelog34 from '@/android-native/fastlane/metadata/android/en-US/changelogs/34.txt?raw';
import fastlaneEnChangelog35 from '@/android-native/fastlane/metadata/android/en-US/changelogs/35.txt?raw';
import fastlaneEnChangelog36 from '@/android-native/fastlane/metadata/android/en-US/changelogs/36.txt?raw';
import fastlaneEnChangelog37 from '@/android-native/fastlane/metadata/android/en-US/changelogs/37.txt?raw';
import fastlaneEnChangelog38 from '@/android-native/fastlane/metadata/android/en-US/changelogs/38.txt?raw';
import fastlaneEnChangelog39 from '@/android-native/fastlane/metadata/android/en-US/changelogs/39.txt?raw';
import fastlaneEnChangelog40 from '@/android-native/fastlane/metadata/android/en-US/changelogs/40.txt?raw';
import fastlaneEnChangelog41 from '@/android-native/fastlane/metadata/android/en-US/changelogs/41.txt?raw';
import fastlaneEnChangelog42 from '@/android-native/fastlane/metadata/android/en-US/changelogs/42.txt?raw';
import fastlaneEnChangelog43 from '@/android-native/fastlane/metadata/android/en-US/changelogs/43.txt?raw';
import fastlaneEnChangelog44 from '@/android-native/fastlane/metadata/android/en-US/changelogs/44.txt?raw';
import fastlaneEnChangelog45 from '@/android-native/fastlane/metadata/android/en-US/changelogs/45.txt?raw';
import fastlaneEnChangelog46 from '@/android-native/fastlane/metadata/android/en-US/changelogs/46.txt?raw';
import fastlaneEnChangelog47 from '@/android-native/fastlane/metadata/android/en-US/changelogs/47.txt?raw';
import fastlaneEnChangelog48 from '@/android-native/fastlane/metadata/android/en-US/changelogs/48.txt?raw';
import fastlaneEnChangelog49 from '@/android-native/fastlane/metadata/android/en-US/changelogs/49.txt?raw';
import fastlaneEnChangelog50 from '@/android-native/fastlane/metadata/android/en-US/changelogs/50.txt?raw';
import fastlaneEnChangelog51 from '@/android-native/fastlane/metadata/android/en-US/changelogs/51.txt?raw';
import fastlaneEnChangelog52 from '@/android-native/fastlane/metadata/android/en-US/changelogs/52.txt?raw';
import fastlaneEnChangelog53 from '@/android-native/fastlane/metadata/android/en-US/changelogs/53.txt?raw';
import fastlaneEnChangelog54 from '@/android-native/fastlane/metadata/android/en-US/changelogs/54.txt?raw';
import fastlaneEnChangelog55 from '@/android-native/fastlane/metadata/android/en-US/changelogs/55.txt?raw';
import fastlaneEnChangelog56 from '@/android-native/fastlane/metadata/android/en-US/changelogs/56.txt?raw';
import fastlaneEnChangelog57 from '@/android-native/fastlane/metadata/android/en-US/changelogs/57.txt?raw';
import fastlaneEnChangelog58 from '@/android-native/fastlane/metadata/android/en-US/changelogs/58.txt?raw';
import fastlaneEnChangelog59 from '@/android-native/fastlane/metadata/android/en-US/changelogs/59.txt?raw';
import fastlaneEnChangelog60 from '@/android-native/fastlane/metadata/android/en-US/changelogs/60.txt?raw';
import fastlaneEnChangelog61 from '@/android-native/fastlane/metadata/android/en-US/changelogs/61.txt?raw';
import fastlaneFaTitle from '@/android-native/fastlane/metadata/android/fa-IR/title.txt?raw';
import fastlaneFaShort from '@/android-native/fastlane/metadata/android/fa-IR/short_description.txt?raw';
import fastlaneFaFull from '@/android-native/fastlane/metadata/android/fa-IR/full_description.txt?raw';
import fastlaneFaChangelog10 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/10.txt?raw';
import fastlaneFaChangelog11 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/11.txt?raw';
import fastlaneFaChangelog12 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/12.txt?raw';
import fastlaneFaChangelog13 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/13.txt?raw';
import fastlaneFaChangelog14 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/14.txt?raw';
import fastlaneFaChangelog15 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/15.txt?raw';
import fastlaneFaChangelog16 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/16.txt?raw';
import fastlaneFaChangelog17 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/17.txt?raw';
import fastlaneFaChangelog18 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/18.txt?raw';
import fastlaneFaChangelog19 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/19.txt?raw';
import fastlaneFaChangelog20 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/20.txt?raw';
import fastlaneFaChangelog21 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/21.txt?raw';
import fastlaneFaChangelog22 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/22.txt?raw';
import fastlaneFaChangelog23 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/23.txt?raw';
import fastlaneFaChangelog24 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/24.txt?raw';
import fastlaneFaChangelog25 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/25.txt?raw';
import fastlaneFaChangelog26 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/26.txt?raw';
import fastlaneFaChangelog27 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/27.txt?raw';
import fastlaneFaChangelog28 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/28.txt?raw';
import fastlaneFaChangelog29 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/29.txt?raw';
import fastlaneFaChangelog30 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/30.txt?raw';
import fastlaneFaChangelog31 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/31.txt?raw';
import fastlaneFaChangelog32 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/32.txt?raw';
import fastlaneFaChangelog33 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/33.txt?raw';
import fastlaneFaChangelog34 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/34.txt?raw';
import fastlaneFaChangelog35 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/35.txt?raw';
import fastlaneFaChangelog36 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/36.txt?raw';
import fastlaneFaChangelog37 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/37.txt?raw';
import fastlaneFaChangelog38 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/38.txt?raw';
import fastlaneFaChangelog39 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/39.txt?raw';
import fastlaneFaChangelog40 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/40.txt?raw';
import fastlaneFaChangelog41 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/41.txt?raw';
import fastlaneFaChangelog42 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/42.txt?raw';
import fastlaneFaChangelog43 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/43.txt?raw';
import fastlaneFaChangelog44 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/44.txt?raw';
import fastlaneFaChangelog45 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/45.txt?raw';
import fastlaneFaChangelog46 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/46.txt?raw';
import fastlaneFaChangelog47 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/47.txt?raw';
import fastlaneFaChangelog48 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/48.txt?raw';
import fastlaneFaChangelog49 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/49.txt?raw';
import fastlaneFaChangelog50 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/50.txt?raw';
import fastlaneFaChangelog51 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/51.txt?raw';
import fastlaneFaChangelog52 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/52.txt?raw';
import fastlaneFaChangelog53 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/53.txt?raw';
import fastlaneFaChangelog54 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/54.txt?raw';
import fastlaneFaChangelog55 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/55.txt?raw';
import fastlaneFaChangelog56 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/56.txt?raw';
import fastlaneFaChangelog57 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/57.txt?raw';
import fastlaneFaChangelog58 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/58.txt?raw';
import fastlaneFaChangelog59 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/59.txt?raw';
import fastlaneFaChangelog60 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/60.txt?raw';
import fastlaneFaChangelog61 from '@/android-native/fastlane/metadata/android/fa-IR/changelogs/61.txt?raw';

const LICENSE_MIT_TEXT = `MIT License

Copyright (c) 2025-2026 Teniment

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
`;

const ANDROID_GITIGNORE_TEXT = `*.iml
.gradle/
/local.properties
/.idea/
.DS_Store
/build/
/app/build/
/captures/
.externalNativeBuild/
.cxx/
/out/
/extracted-android/
*.apk
*.aab
*.ap_
*.dex
*.class
*.jks
*.keystore
`;

export interface ZipEntrySpec {
  path: string;
  content: string | Uint8Array;
}

export const ANDROID_WORKFLOW_YAML = workflowYml;

export const ANDROID_NATIVE_FILES: ZipEntrySpec[] = [
  { path: '.github/workflows/build-android-apk.yml', content: workflowYml },
  { path: '.devcontainer/devcontainer.json', content: devcontainerJson },
  { path: '.devcontainer/setup.sh', content: devcontainerSetupSh },
  { path: 'README.md', content: readmeMd },
  { path: 'LICENSE', content: LICENSE_MIT_TEXT },
  { path: '.gitignore', content: ANDROID_GITIGNORE_TEXT },
  { path: 'settings.gradle.kts', content: settingsGradleKts },
  { path: 'build.gradle.kts', content: rootBuildGradleKts },
  { path: 'gradle.properties', content: gradleProperties },
  { path: 'gradle/wrapper/gradle-wrapper.properties', content: gradleWrapperProperties },
  { path: 'driver-cores.json', content: driverCoresJson },
  { path: 'app/build.gradle.kts', content: appBuildGradleKts },
  { path: 'app/proguard-rules.pro', content: proguardRules },
  { path: 'app/src/main/AndroidManifest.xml', content: androidManifestXml },
  { path: 'app/src/main/res/xml/device_filter.xml', content: deviceFilterXml },
  { path: 'app/src/main/res/values/strings.xml', content: stringsXml },
  { path: 'app/src/main/res/values/themes.xml', content: themesXml },
  { path: 'app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml', content: icLauncherXml },
  { path: 'app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml', content: icLauncherRoundXml },
  { path: 'app/src/main/res/drawable/ic_app_launcher.xml', content: icAppLauncherXml },
  { path: 'app/src/main/res/drawable/ic_launcher_background.xml', content: icLauncherBgXml },
  { path: 'app/src/main/res/drawable/ic_launcher_foreground.xml', content: icLauncherFgXml },
  { path: 'app/src/main/java/com/otgflashtool/app/MainActivity.kt', content: mainActivityKt },
  { path: 'app/src/main/java/com/otgflashtool/app/i18n/AppStrings.kt', content: appStringsKt },
  { path: 'app/src/main/java/com/otgflashtool/app/i18n/AppStringsEn.kt', content: appStringsEnKt },
  { path: 'app/src/main/java/com/otgflashtool/app/i18n/AppStringsFa.kt', content: appStringsFaKt },
  { path: 'app/src/main/java/com/otgflashtool/app/i18n/AppStringsWorldA.kt', content: appStringsWorldAKt },
  { path: 'app/src/main/java/com/otgflashtool/app/i18n/AppStringsWorldB.kt', content: appStringsWorldBKt },
  { path: 'app/src/main/java/com/otgflashtool/app/i18n/RootToolkitStrings.kt', content: rootToolkitStringsKt },
  { path: 'app/src/main/java/com/otgflashtool/app/service/FlashForegroundService.kt', content: flashForegroundServiceKt },
  { path: 'app/src/main/java/com/otgflashtool/app/usb/DriverCoreUpdaterEngine.kt', content: driverCoreUpdaterEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/usb/NativeUsbCore.kt', content: nativeUsbCoreKt },
  { path: 'app/src/main/java/com/otgflashtool/app/protocol/DownloadModeProtocol.kt', content: downloadModeProtocolKt },
  { path: 'app/src/main/java/com/otgflashtool/app/protocol/SamsungAtModemProtocol.kt', content: samsungAtModemProtocolKt },
  { path: 'app/src/main/java/com/otgflashtool/app/protocol/FastbootProtocol.kt', content: fastbootProtocolKt },
  { path: 'app/src/main/java/com/otgflashtool/app/protocol/AdbProtocol.kt', content: adbProtocolKt },
  { path: 'app/src/main/java/com/otgflashtool/app/protocol/HuaweiHonorProtocol.kt', content: huaweiHonorProtocolKt },
  { path: 'app/src/main/java/com/otgflashtool/app/protocol/UniversalBrandProtocol.kt', content: universalBrandProtocolKt },
  { path: 'app/src/main/java/com/otgflashtool/app/root/RootEngine.kt', content: rootEngineKt },
  { path: 'app/src/main/aidl/com/otgflashtool/app/shizuku/IShizukuShellService.aidl', content: shizukuServiceAidl },
  { path: 'app/src/main/java/com/otgflashtool/app/shizuku/ShizukuShellUserService.kt', content: shizukuShellUserServiceKt },
  { path: 'app/src/main/java/com/otgflashtool/app/shizuku/ShizukuEngine.kt', content: shizukuEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/CustomRomRecoveryEngine.kt', content: customRomRecoveryEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/RepairToolkitCatalog.kt', content: repairToolkitCatalogKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/TerminalEmulatorEngine.kt', content: terminalEmulatorEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/HybridRecoveryEngine.kt', content: hybridRecoveryEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/PayloadDumperEngine.kt', content: payloadDumperEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/ChipsetUnbrickEngine.kt', content: chipsetUnbrickEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/AppManagerAndKnoxEngine.kt', content: appManagerAndKnoxEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/DiagnosticsAndMacrosEngine.kt', content: diagnosticsAndMacrosEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/FirmwareLibraryEngine.kt', content: firmwareLibraryEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/PeerLinkEngine.kt', content: peerLinkEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/MultiAppToolboxEngine.kt', content: multiAppToolboxEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/StockRestoreAndPatchEngine.kt', content: stockRestoreAndPatchEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/SamsungCscEngine.kt', content: samsungCscEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/PatchFinderEngine.kt', content: patchFinderEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/BuildPropEngine.kt', content: buildPropEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/EcosystemCatalogEngine.kt', content: ecosystemCatalogEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/ProGuardSuiteEngine.kt', content: proGuardSuiteEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/LinuxAndServiceEngine.kt', content: linuxAndServiceEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/tools/SecurityAndRollbackEngine.kt', content: securityAndRollbackEngineKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/RootAndToolkitTab.kt', content: rootAndToolkitTabKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/RootPowerToolsUi.kt', content: rootPowerToolsUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/EcosystemHubUi.kt', content: ecosystemHubUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/ProGuardSuiteUi.kt', content: proGuardSuiteUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/LinuxAndServiceUi.kt', content: linuxAndServiceUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/SecurityAndRollbackUi.kt', content: securityAndRollbackUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/TerminalEmulatorUi.kt', content: terminalEmulatorUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/HybridRecoveryUi.kt', content: hybridRecoveryUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/ProToolkitUi.kt', content: proToolkitUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/PeerLinkUi.kt', content: peerLinkUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/OtgMonitorAndParsersUi.kt', content: otgMonitorAndParsersUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/StockRestoreAndPatchUi.kt', content: stockRestoreAndPatchUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/DriverCoreUpdaterUi.kt', content: driverCoreUpdaterUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/SamsungCscChangerUi.kt', content: samsungCscChangerUiKt },
  { path: 'app/src/main/java/com/otgflashtool/app/ui/BeginnerGuideSection.kt', content: beginnerGuideSectionKt },
  { path: 'app/src/main/java/com/otgflashtool/app/util/AppHelpers.kt', content: appHelpersKt },
  { path: 'fastlane/metadata/android/en-US/title.txt', content: fastlaneEnTitle },
  { path: 'fastlane/metadata/android/en-US/short_description.txt', content: fastlaneEnShort },
  { path: 'fastlane/metadata/android/en-US/full_description.txt', content: fastlaneEnFull },
  { path: 'fastlane/metadata/android/en-US/changelogs/10.txt', content: fastlaneEnChangelog10 },
  { path: 'fastlane/metadata/android/en-US/changelogs/11.txt', content: fastlaneEnChangelog11 },
  { path: 'fastlane/metadata/android/en-US/changelogs/12.txt', content: fastlaneEnChangelog12 },
  { path: 'fastlane/metadata/android/en-US/changelogs/13.txt', content: fastlaneEnChangelog13 },
  { path: 'fastlane/metadata/android/en-US/changelogs/14.txt', content: fastlaneEnChangelog14 },
  { path: 'fastlane/metadata/android/en-US/changelogs/15.txt', content: fastlaneEnChangelog15 },
  { path: 'fastlane/metadata/android/en-US/changelogs/16.txt', content: fastlaneEnChangelog16 },
  { path: 'fastlane/metadata/android/en-US/changelogs/17.txt', content: fastlaneEnChangelog17 },
  { path: 'fastlane/metadata/android/en-US/changelogs/18.txt', content: fastlaneEnChangelog18 },
  { path: 'fastlane/metadata/android/en-US/changelogs/19.txt', content: fastlaneEnChangelog19 },
  { path: 'fastlane/metadata/android/en-US/changelogs/20.txt', content: fastlaneEnChangelog20 },
  { path: 'fastlane/metadata/android/en-US/changelogs/21.txt', content: fastlaneEnChangelog21 },
  { path: 'fastlane/metadata/android/en-US/changelogs/22.txt', content: fastlaneEnChangelog22 },
  { path: 'fastlane/metadata/android/en-US/changelogs/23.txt', content: fastlaneEnChangelog23 },
  { path: 'fastlane/metadata/android/en-US/changelogs/24.txt', content: fastlaneEnChangelog24 },
  { path: 'fastlane/metadata/android/en-US/changelogs/25.txt', content: fastlaneEnChangelog25 },
  { path: 'fastlane/metadata/android/en-US/changelogs/26.txt', content: fastlaneEnChangelog26 },
  { path: 'fastlane/metadata/android/en-US/changelogs/27.txt', content: fastlaneEnChangelog27 },
  { path: 'fastlane/metadata/android/en-US/changelogs/28.txt', content: fastlaneEnChangelog28 },
  { path: 'fastlane/metadata/android/en-US/changelogs/29.txt', content: fastlaneEnChangelog29 },
  { path: 'fastlane/metadata/android/en-US/changelogs/30.txt', content: fastlaneEnChangelog30 },
  { path: 'fastlane/metadata/android/en-US/changelogs/31.txt', content: fastlaneEnChangelog31 },
  { path: 'fastlane/metadata/android/en-US/changelogs/32.txt', content: fastlaneEnChangelog32 },
  { path: 'fastlane/metadata/android/en-US/changelogs/33.txt', content: fastlaneEnChangelog33 },
  { path: 'fastlane/metadata/android/en-US/changelogs/34.txt', content: fastlaneEnChangelog34 },
  { path: 'fastlane/metadata/android/en-US/changelogs/35.txt', content: fastlaneEnChangelog35 },
  { path: 'fastlane/metadata/android/en-US/changelogs/36.txt', content: fastlaneEnChangelog36 },
  { path: 'fastlane/metadata/android/en-US/changelogs/37.txt', content: fastlaneEnChangelog37 },
  { path: 'fastlane/metadata/android/en-US/changelogs/38.txt', content: fastlaneEnChangelog38 },
  { path: 'fastlane/metadata/android/en-US/changelogs/39.txt', content: fastlaneEnChangelog39 },
  { path: 'fastlane/metadata/android/en-US/changelogs/40.txt', content: fastlaneEnChangelog40 },
  { path: 'fastlane/metadata/android/en-US/changelogs/41.txt', content: fastlaneEnChangelog41 },
  { path: 'fastlane/metadata/android/en-US/changelogs/42.txt', content: fastlaneEnChangelog42 },
  { path: 'fastlane/metadata/android/en-US/changelogs/43.txt', content: fastlaneEnChangelog43 },
  { path: 'fastlane/metadata/android/en-US/changelogs/44.txt', content: fastlaneEnChangelog44 },
  { path: 'fastlane/metadata/android/en-US/changelogs/45.txt', content: fastlaneEnChangelog45 },
  { path: 'fastlane/metadata/android/en-US/changelogs/46.txt', content: fastlaneEnChangelog46 },
  { path: 'fastlane/metadata/android/en-US/changelogs/47.txt', content: fastlaneEnChangelog47 },
  { path: 'fastlane/metadata/android/en-US/changelogs/48.txt', content: fastlaneEnChangelog48 },
  { path: 'fastlane/metadata/android/en-US/changelogs/49.txt', content: fastlaneEnChangelog49 },
  { path: 'fastlane/metadata/android/en-US/changelogs/50.txt', content: fastlaneEnChangelog50 },
  { path: 'fastlane/metadata/android/en-US/changelogs/51.txt', content: fastlaneEnChangelog51 },
  { path: 'fastlane/metadata/android/en-US/changelogs/52.txt', content: fastlaneEnChangelog52 },
  { path: 'fastlane/metadata/android/en-US/changelogs/53.txt', content: fastlaneEnChangelog53 },
  { path: 'fastlane/metadata/android/en-US/changelogs/54.txt', content: fastlaneEnChangelog54 },
  { path: 'fastlane/metadata/android/en-US/changelogs/55.txt', content: fastlaneEnChangelog55 },
  { path: 'fastlane/metadata/android/en-US/changelogs/56.txt', content: fastlaneEnChangelog56 },
  { path: 'fastlane/metadata/android/en-US/changelogs/57.txt', content: fastlaneEnChangelog57 },
  { path: 'fastlane/metadata/android/en-US/changelogs/58.txt', content: fastlaneEnChangelog58 },
  { path: 'fastlane/metadata/android/en-US/changelogs/59.txt', content: fastlaneEnChangelog59 },
  { path: 'fastlane/metadata/android/en-US/changelogs/60.txt', content: fastlaneEnChangelog60 },
  { path: 'fastlane/metadata/android/en-US/changelogs/61.txt', content: fastlaneEnChangelog61 },
  { path: 'fastlane/metadata/android/fa-IR/title.txt', content: fastlaneFaTitle },
  { path: 'fastlane/metadata/android/fa-IR/short_description.txt', content: fastlaneFaShort },
  { path: 'fastlane/metadata/android/fa-IR/full_description.txt', content: fastlaneFaFull },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/10.txt', content: fastlaneFaChangelog10 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/11.txt', content: fastlaneFaChangelog11 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/12.txt', content: fastlaneFaChangelog12 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/13.txt', content: fastlaneFaChangelog13 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/14.txt', content: fastlaneFaChangelog14 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/15.txt', content: fastlaneFaChangelog15 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/16.txt', content: fastlaneFaChangelog16 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/17.txt', content: fastlaneFaChangelog17 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/18.txt', content: fastlaneFaChangelog18 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/19.txt', content: fastlaneFaChangelog19 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/20.txt', content: fastlaneFaChangelog20 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/21.txt', content: fastlaneFaChangelog21 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/22.txt', content: fastlaneFaChangelog22 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/23.txt', content: fastlaneFaChangelog23 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/24.txt', content: fastlaneFaChangelog24 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/25.txt', content: fastlaneFaChangelog25 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/26.txt', content: fastlaneFaChangelog26 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/27.txt', content: fastlaneFaChangelog27 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/28.txt', content: fastlaneFaChangelog28 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/29.txt', content: fastlaneFaChangelog29 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/30.txt', content: fastlaneFaChangelog30 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/31.txt', content: fastlaneFaChangelog31 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/32.txt', content: fastlaneFaChangelog32 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/33.txt', content: fastlaneFaChangelog33 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/34.txt', content: fastlaneFaChangelog34 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/35.txt', content: fastlaneFaChangelog35 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/36.txt', content: fastlaneFaChangelog36 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/37.txt', content: fastlaneFaChangelog37 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/38.txt', content: fastlaneFaChangelog38 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/39.txt', content: fastlaneFaChangelog39 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/40.txt', content: fastlaneFaChangelog40 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/41.txt', content: fastlaneFaChangelog41 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/42.txt', content: fastlaneFaChangelog42 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/43.txt', content: fastlaneFaChangelog43 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/44.txt', content: fastlaneFaChangelog44 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/45.txt', content: fastlaneFaChangelog45 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/46.txt', content: fastlaneFaChangelog46 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/47.txt', content: fastlaneFaChangelog47 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/48.txt', content: fastlaneFaChangelog48 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/49.txt', content: fastlaneFaChangelog49 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/50.txt', content: fastlaneFaChangelog50 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/51.txt', content: fastlaneFaChangelog51 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/52.txt', content: fastlaneFaChangelog52 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/53.txt', content: fastlaneFaChangelog53 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/54.txt', content: fastlaneFaChangelog54 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/55.txt', content: fastlaneFaChangelog55 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/56.txt', content: fastlaneFaChangelog56 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/57.txt', content: fastlaneFaChangelog57 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/58.txt', content: fastlaneFaChangelog58 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/59.txt', content: fastlaneFaChangelog59 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/60.txt', content: fastlaneFaChangelog60 },
  { path: 'fastlane/metadata/android/fa-IR/changelogs/61.txt', content: fastlaneFaChangelog61 },
];

const CRC32_TABLE = (() => {
  const table = new Uint32Array(256);
  for (let i = 0; i < 256; i++) {
    let c = i;
    for (let k = 0; k < 8; k++) {
      c = (c & 1) !== 0 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    }
    table[i] = c >>> 0;
  }
  return table;
})();

function crc32(bytes: Uint8Array): number {
  let crc = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) {
    crc = CRC32_TABLE[(crc ^ bytes[i]) & 0xff] ^ (crc >>> 8);
  }
  return (crc ^ 0xffffffff) >>> 0;
}

/**
 * Pure TypeScript PKZIP (STORE, UTF-8) archive builder with zero external dependencies.
 */
export function buildZipBlob(entries: ZipEntrySpec[]): Blob {
  const encoder = new TextEncoder();
  const now = new Date();
  const dosTime =
    ((now.getHours() & 0x1f) << 11) |
    ((now.getMinutes() & 0x3f) << 5) |
    ((now.getSeconds() >> 1) & 0x1f);
  const dosDate =
    (((Math.max(1980, now.getFullYear()) - 1980) & 0x7f) << 9) |
    (((now.getMonth() + 1) & 0x0f) << 5) |
    (now.getDate() & 0x1f);

  const localChunks: Uint8Array[] = [];
  const centralChunks: Uint8Array[] = [];
  let offset = 0;

  for (const entry of entries) {
    const nameBytes = encoder.encode(entry.path);
    const dataBytes = typeof entry.content === 'string' ? encoder.encode(entry.content) : entry.content;
    const crc = crc32(dataBytes);
    const size = dataBytes.length;

    const localHeader = new Uint8Array(30 + nameBytes.length);
    const lhView = new DataView(localHeader.buffer);
    lhView.setUint32(0, 0x04034b50, true);
    lhView.setUint16(4, 20, true);
    lhView.setUint16(6, 0x0800, true);
    lhView.setUint16(8, 0, true);
    lhView.setUint16(10, dosTime, true);
    lhView.setUint16(12, dosDate, true);
    lhView.setUint32(14, crc, true);
    lhView.setUint32(18, size, true);
    lhView.setUint32(22, size, true);
    lhView.setUint16(26, nameBytes.length, true);
    lhView.setUint16(28, 0, true);
    localHeader.set(nameBytes, 30);

    localChunks.push(localHeader, dataBytes);

    const centralHeader = new Uint8Array(46 + nameBytes.length);
    const chView = new DataView(centralHeader.buffer);
    chView.setUint32(0, 0x02014b50, true);
    chView.setUint16(4, 20, true);
    chView.setUint16(6, 20, true);
    chView.setUint16(8, 0x0800, true);
    chView.setUint16(10, 0, true);
    chView.setUint16(12, dosTime, true);
    chView.setUint16(14, dosDate, true);
    chView.setUint32(16, crc, true);
    chView.setUint32(20, size, true);
    chView.setUint32(24, size, true);
    chView.setUint16(28, nameBytes.length, true);
    chView.setUint16(30, 0, true);
    chView.setUint16(32, 0, true);
    chView.setUint16(34, 0, true);
    chView.setUint16(36, 0, true);
    chView.setUint32(38, 0, true);
    chView.setUint32(42, offset, true);
    centralHeader.set(nameBytes, 46);

    centralChunks.push(centralHeader);
    offset += localHeader.length + dataBytes.length;
  }

  let centralSize = 0;
  for (const c of centralChunks) centralSize += c.length;

  const eocd = new Uint8Array(22);
  const eocdView = new DataView(eocd.buffer);
  eocdView.setUint32(0, 0x06054b50, true);
  eocdView.setUint16(4, 0, true);
  eocdView.setUint16(6, 0, true);
  eocdView.setUint16(8, entries.length, true);
  eocdView.setUint16(10, entries.length, true);
  eocdView.setUint32(12, centralSize, true);
  eocdView.setUint32(16, offset, true);
  eocdView.setUint16(20, 0, true);

  const totalLength = offset + centralSize + eocd.length;
  const archive = new Uint8Array(totalLength);
  let cursor = 0;
  for (const chunk of localChunks) {
    archive.set(chunk, cursor);
    cursor += chunk.length;
  }
  for (const chunk of centralChunks) {
    archive.set(chunk, cursor);
    cursor += chunk.length;
  }
  archive.set(eocd, cursor);

  return new Blob([archive], { type: 'application/zip' });
}

export async function downloadAndroidNativeProjectZip(): Promise<void> {
  const entries: ZipEntrySpec[] = [...ANDROID_NATIVE_FILES];
  try {
    const resp = await fetch('/pwa-512x512.png');
    if (resp.ok) {
      const iconBytes = new Uint8Array(await resp.arrayBuffer());
      entries.push(
        { path: 'fastlane/metadata/android/en-US/images/icon.png', content: iconBytes },
        { path: 'fastlane/metadata/android/fa-IR/images/icon.png', content: iconBytes }
      );
    }
  } catch {
    // Fallback gracefully if icon fetch fails offline
  }

  const blob = buildZipBlob(entries);
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = 'OTGFlashTool-Android-Native.zip';
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  window.setTimeout(() => URL.revokeObjectURL(url), 5000);
}
