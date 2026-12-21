# راهنمای ارسال OTG FlashTool به F-Droid

## وضعیت بررسی آمادگی (v4.3.7 · Build 56)

موارد تاییدشده در `android-native/`:
- **مجوز متن‌باز:** `MIT` (`LICENSE` و `android-native/LICENSE`)
- **شناسه پکیج یکتا:** `com.otgflashtool.app`
- **وابستگی‌ها:** ۱۰۰٪ آزاد (AndroidX / Compose / Coroutines / Shizuku API / XZ / Commons Compress) — بدون Google Play Services، Firebase، تبلیغات یا ردیاب
- **باینری از پیش کامپایل‌شده:** هیچ فایل `.jar`، `.aar`، `.so`، `.apk` یا `.dex` داخل `android-native/` وجود ندارد
- **`dependenciesInfo`:** هر دو گزینه `includeInApk = false` و `includeInBundle = false` فعال است (سازگار با بیلدهای قابل بازتولید F-Droid)
- **امضای Release:** در نبود متغیرهای محیطی، بدون خطا خروجی `app-release-unsigned.apk` می‌سازد تا F-Droid با کلید خودش امضا کند
- **Gradle Wrapper:** `gradle-wrapper.properties` دارای `gradle-8.7-bin.zip` به همراه `distributionSha256Sum` معتبر است
- **تگ معتبر Git:** تگ `v4.3.7` روی ریپوی `MasterTeniment/otg-flasher-v4` موجود است (`8d37795830d1787ace1ee77140589679d4a19aef`)
- **Fastlane Metadata:** پوشه `fastlane/metadata/android/` (فارسی و انگلیسی، آیکون ۵۱۲×۵۱۲، توضیحات و changelogهای ۱۰ تا ۵۶) آماده و همگام است

## دو نکته مهم برای ثبت و تگ‌های بعدی
1. فایل `OTGFlashTool-Android-Native.zip` و کپی قدیمی `app/` (نسخه `4.1.0`) از ریشه پروژه حذف شدند تا از تگ بعدی (`v4.3.8` به بعد) مخزن کاملاً تمیز باشد. برای تگ فعلی `v4.3.7` هم `scandelete` داخل `fdroid/com.otgflashtool.app.yml` اضافه شده است تا اسکنر F-Droid خطا ندهد.
2. برنامه فقط وقتی کاربر بخواهد با `UpdateChecker` گیت‌هاب را چک می‌کند و صفحه Releases را باز می‌کند (بدون نصب مخفیانه APK). فایل `driver-cores.json` هم صرفاً داده JSON قوانین VID/PID است نه کد اجرایی. در صورت سوال داور، همین توضیح را در MR بنویس.

## مراحل ثبت در GitLab F-Droid
1. وارد https://gitlab.com/fdroid/fdroiddata شو و ریپو را **Fork** کن.
2. یک برنچ جدید بساز (مثلاً `add-com.otgflashtool.app`).
3. فایل `fdroid/com.otgflashtool.app.yml` را در مسیر زیر اضافه کن:
   `metadata/com.otgflashtool.app.yml`
4. یک **Merge Request** روی `fdroid/fdroiddata` باز کن:
   - **Title:** `New App: com.otgflashtool.app`
   - **Description:**
     ```markdown
     * [x] The app complies with the [inclusion criteria](https://f-droid.org/en/docs/Inclusion_Policy/).
     * [x] The original app author has been notified (and supports the inclusion).
     * [x] All related fdroiddata issues have been referenced in this merge request.
     * [x] Builds with `fdroid build` and is completely FOSS (MIT, no GMS/Firebase/trackers).

     Notes for reviewers:
     - Active repository is `MasterTeniment/otg-flasher-v4` (older `otg-flasher` is deprecated).
     - The Gradle project lives in `android-native/` (`subdir: android-native/app`), using Gradle 8.7 with verified `distributionSha256Sum`.
     - Core flashing, ADB/Fastboot, OTG Change CSC, read-only `build.prop` inspection, and SAF Patch Finder require no root. Optional tools in the Root tab require user-granted `su` or Shizuku Root.
     - `driver-cores.json` is declarative USB VID/PID JSON metadata only (no executable code).
     - Update checker only queries GitHub Releases API on request and opens the release page (no self-installing updater).
     ```
5. منتظر اجرای CI و بررسی داوران F-Droid بمان.
