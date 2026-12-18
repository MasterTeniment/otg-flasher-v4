import { useState } from 'react';
import {
  Check,
  CheckCircle2,
  Copy,
  Cpu,
  Download,
  ExternalLink,
  FolderArchive,
  Smartphone,
  Terminal,
  WifiOff,
  X,
} from 'lucide-react';
import { useOnlineStatus, usePWAInstall } from '../hooks/usePWAInstall';
import { SAMSUNG_USB_DRIVER_PROFILES } from '../protocol/samsungUsbDriver';
import {
  ANDROID_NATIVE_FILES,
  ANDROID_WORKFLOW_YAML,
  downloadAndroidNativeProjectZip,
} from '../utils/androidProjectZip';

interface AppInstallCardProps {
  compact?: boolean;
}

export function AppInstallCard({ compact = false }: AppInstallCardProps) {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showManualModal, setShowManualModal] = useState(false);
  const [showAndroidModal, setShowAndroidModal] = useState(false);
  const [showDriverList, setShowDriverList] = useState(false);
  const [downloadedZip, setDownloadedZip] = useState(false);
  const [copiedWorkflow, setCopiedWorkflow] = useState(false);

  const handleInstallClick = async () => {
    if (isInstallable) {
      await install();
    } else {
      setShowManualModal(true);
    }
  };

  const handleDownloadAndroidZip = () => {
    downloadAndroidNativeProjectZip();
    setDownloadedZip(true);
    setShowAndroidModal(true);
  };

  const handleCopyWorkflow = async () => {
    try {
      await navigator.clipboard.writeText(ANDROID_WORKFLOW_YAML);
      setCopiedWorkflow(true);
      window.setTimeout(() => setCopiedWorkflow(false), 2500);
    } catch {
      // Clipboard blocked in restricted context; ZIP already contains workflow file
    }
  };

  const currentUrl = typeof window !== 'undefined' ? window.location.href : '';

  return (
    <>
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden">
        <div className="p-4 sm:p-5 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
          <div className="flex items-start gap-3 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-blue-50 dark:bg-blue-950/50 border border-blue-200 dark:border-blue-900 flex items-center justify-center text-blue-700 dark:text-blue-400 shrink-0">
              <Smartphone className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <h2 className="text-sm font-bold text-slate-900 dark:text-slate-100">
                اپلیکیشن نیتیو اندروید (APK + UsbManager) و نسخه آفلاین PWA
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 leading-relaxed">
                سورس کامل Kotlin با <span className="font-mono text-slate-700 dark:text-slate-300" dir="ltr">UsbManager</span>، <span className="font-mono text-slate-700 dark:text-slate-300" dir="ltr">device_filter.xml</span> و ساخت خودکار <span className="font-mono text-slate-700 dark:text-slate-300" dir="ltr">OTGFlashTool.apk</span> در GitHub Actions ({ANDROID_NATIVE_FILES.length} فایل آماده)، به همراه درایور وب <span className="font-mono text-slate-700 dark:text-slate-300" dir="ltr">USB CDC-ACM</span>.
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={handleDownloadAndroidZip}
              className="min-h-[44px] px-4 py-2 text-xs font-semibold rounded-xl bg-emerald-600 hover:bg-emerald-700 dark:bg-emerald-600 dark:hover:bg-emerald-500 text-white transition-colors flex items-center gap-2 whitespace-nowrap"
            >
              <FolderArchive className="w-4 h-4 shrink-0" />
              <span>دانلود سورس APK اندروید v4.3.5 (.zip)</span>
            </button>

            <button
              type="button"
              onClick={() => setShowDriverList((v) => !v)}
              className="min-h-[44px] px-3.5 py-2 text-xs font-medium rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors flex items-center gap-1.5 whitespace-nowrap"
            >
              <Cpu className="w-4 h-4 shrink-0" />
              <span>{showDriverList ? 'بستن لیست درایور' : 'جزئیات درایور USB'}</span>
            </button>

            {isInstalled ? (
              <div className="min-h-[44px] px-3.5 py-2 text-xs font-semibold text-emerald-700 dark:text-emerald-400 flex items-center gap-1.5 whitespace-nowrap">
                <CheckCircle2 className="w-4 h-4 shrink-0" />
                <span>نصب شده روی دستگاه</span>
              </div>
            ) : (
              <button
                type="button"
                onClick={handleInstallClick}
                className="min-h-[44px] px-4 py-2 text-xs font-semibold rounded-xl bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white transition-colors flex items-center gap-2 whitespace-nowrap"
              >
                <Download className="w-4 h-4 shrink-0" />
                <span>{isInstallable ? 'نصب مستقیم وب‌اپ' : 'نصب وب‌اپ (PWA)'}</span>
              </button>
            )}
          </div>
        </div>

        {/* Built-in Samsung USB Driver Registry Drawer */}
        {showDriverList && (
          <div className="border-t border-slate-200 dark:border-slate-800 p-4 sm:p-5 bg-slate-50/70 dark:bg-slate-900/50 space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
              <div className="space-y-1">
                <div className="font-semibold text-slate-900 dark:text-slate-100">
                  در گوشی اندروید (موبایل به موبایل OTG)
                </div>
                <p className="text-slate-600 dark:text-slate-400 leading-relaxed">
                  اندروید به فایل <span className="font-mono" dir="ltr">.exe</span> ویندوز نیاز ندارد. در نسخه نیتیو اندروید (<span className="font-mono" dir="ltr">FlashOdin.apk</span>) کرنل اندروید با <span className="font-mono" dir="ltr">claimInterface(iface, true)</span> آزاد می‌شود و فرمان‌های <span className="font-mono" dir="ltr">Samsung CDC-ACM</span> مستقیماً از طریق <span className="font-mono" dir="ltr">UsbManager</span> ارسال می‌گردند.
                </p>
              </div>
              <div className="space-y-1">
                <div className="font-semibold text-slate-900 dark:text-slate-100">
                  در کامپیوتر ویندوز (در صورت استفاده با PC)
                </div>
                <p className="text-slate-600 dark:text-slate-400 leading-relaxed">
                  مرورگر Chrome در ویندوز برای دسترسی WebUSB به جای درایور COM قدیمی، از درایور استاندارد <span className="font-mono" dir="ltr">WinUSB</span> (قابل تنظیم با ابزار Zadig روی شناسه <span className="font-mono" dir="ltr">04E8:685D</span>) استفاده می‌کند.
                </p>
              </div>
            </div>

            {!compact && (
              <div className="overflow-x-auto border border-slate-200 dark:border-slate-800 rounded-xl bg-white dark:bg-slate-950">
                <table className="w-full text-xs">
                  <thead>
                    <tr className="border-b border-slate-200 dark:border-slate-800 text-slate-500 dark:text-slate-400">
                      <th className="px-3.5 py-2.5 text-right font-semibold">کد پروفایل</th>
                      <th className="px-3.5 py-2.5 text-right font-semibold">VID : PID</th>
                      <th className="px-3.5 py-2.5 text-right font-semibold">شرح درایور سامسونگ</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {SAMSUNG_USB_DRIVER_PROFILES.map((p) => (
                      <tr key={p.code}>
                        <td className="px-3.5 py-2 font-mono text-slate-700 dark:text-slate-300" dir="ltr">
                          {p.code}
                        </td>
                        <td className="px-3.5 py-2 font-mono tabular-nums text-blue-700 dark:text-blue-400 font-semibold" dir="ltr">
                          0x{p.vendorId.toString(16).toUpperCase().padStart(4, '0')}:0x
                          {p.productId.toString(16).toUpperCase().padStart(4, '0')}
                        </td>
                        <td className="px-3.5 py-2 text-slate-700 dark:text-slate-300">
                          {p.nameFa}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}
      </section>

      {/* Native Android Kotlin + GitHub Actions APK Build Modal */}
      {showAndroidModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="android-apk-modal-title"
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-950/60 backdrop-blur-sm p-0 sm:p-4"
        >
          <div className="w-full sm:max-w-lg bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-t-3xl sm:rounded-2xl overflow-hidden shadow-2xl">
            <div className="px-5 py-4 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between gap-3">
              <h3
                id="android-apk-modal-title"
                className="text-base font-bold text-slate-900 dark:text-slate-100"
              >
                دریافت فایل نصبی FlashOdin.apk از GitHub Actions
              </h3>
              <button
                type="button"
                onClick={() => setShowAndroidModal(false)}
                aria-label="بستن"
                className="min-h-[44px] min-w-[44px] rounded-lg flex items-center justify-center text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-5 space-y-4 text-xs sm:text-sm text-slate-700 dark:text-slate-300 leading-relaxed max-h-[75vh] overflow-y-auto">
              {downloadedZip && (
                <div className="p-3 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-900 text-emerald-800 dark:text-emerald-200 text-xs font-medium flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 shrink-0" />
                  <span>
                    فایل <strong className="font-mono" dir="ltr">OTGFlashTool-Android-Native.zip</strong> دانلود شد (شامل {ANDROID_NATIVE_FILES.length + 2} فایل Kotlin، XML، متادیتای Fastlane و آیکون ۵۱۲×۵۱۲).
                  </span>
                </div>
              )}

              <ol className="space-y-3 list-decimal list-inside">
                <li>
                  فایل <span className="font-mono text-slate-900 dark:text-slate-100" dir="ltr">OTGFlashTool-Android-Native.zip</span> را از بخش <strong>Add file → Upload files</strong> در ریشه ریپازیتوری گیت‌هاب آپلود و <strong>Commit</strong> کنید.
                </li>
                <li>
                  در گیت‌هاب فایل{' '}
                  <span className="font-mono text-slate-900 dark:text-slate-100" dir="ltr">
                    .github/workflows/build-android-apk.yml
                  </span>{' '}
                  را با دکمه زیر کپی و به‌روزرسانی (<strong>Commit</strong>) کنید.
                </li>
                <li>
                  گیت‌هاب به‌صورت خودکار با Gradle 8.7 کامپایل می‌کند و فایل نصبی{' '}
                  <strong className="font-mono" dir="ltr">OTGFlashTool.apk</strong> (یا نسخه Release امضاشده هنگام ثبت Secretهای امضا و تگ <span className="font-mono" dir="ltr">v*</span>) را در بخش <strong>Releases</strong> و <strong>Actions → Artifacts</strong> آماده دانلود می‌کند.
                </li>
              </ol>

              <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-950 border border-slate-200 dark:border-slate-800 text-xs space-y-2">
                <div className="font-semibold text-slate-900 dark:text-slate-100">
                  کپی سریع فایل Workflow برای گیت‌هاب:
                </div>
                <p className="text-slate-600 dark:text-slate-400">
                  این Workflow از سورس مستقیم ریشه (یا فایل زیپ <span className="font-mono" dir="ltr">OTGFlashTool-Android-Native.zip</span>) با Gradle 8.7 هم نسخه Release و هم Debug (<span className="font-mono" dir="ltr">OTGFlashTool.apk</span>) را می‌سازد.
                </p>
                <div className="flex flex-wrap gap-2 pt-1">
                  <button
                    type="button"
                    onClick={handleCopyWorkflow}
                    className="min-h-[40px] px-3 py-1.5 text-xs font-medium rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 flex items-center gap-1.5 whitespace-nowrap"
                  >
                    {copiedWorkflow ? (
                      <>
                        <Check className="w-3.5 h-3.5 text-emerald-600 dark:text-emerald-400" />
                        <span>کد Workflow کپی شد</span>
                      </>
                    ) : (
                      <>
                        <Copy className="w-3.5 h-3.5" />
                        <span>کپی فایل build-android-apk.yml</span>
                      </>
                    )}
                  </button>
                  <button
                    type="button"
                    onClick={() => downloadAndroidNativeProjectZip()}
                    className="min-h-[40px] px-3 py-1.5 text-xs font-medium rounded-lg border border-emerald-300 dark:border-emerald-800 bg-emerald-50 dark:bg-emerald-950/40 text-emerald-800 dark:text-emerald-200 hover:bg-emerald-100 dark:hover:bg-emerald-900/50 flex items-center gap-1.5 whitespace-nowrap"
                  >
                    <Download className="w-3.5 h-3.5" />
                    <span>دانلود مجدد ZIP</span>
                  </button>
                  <a
                    href="https://github.com/codespaces/new?hide_repo_select=true&ref=main&repo=MasterTeniment/otg-flasher-v4"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="min-h-[40px] px-3 py-1.5 text-xs font-medium rounded-lg border border-blue-300 dark:border-blue-800 bg-blue-50 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 hover:bg-blue-100 dark:hover:bg-blue-900/50 flex items-center gap-1.5 whitespace-nowrap"
                  >
                    <Terminal className="w-3.5 h-3.5" />
                    <span>باز کردن در GitHub Codespaces</span>
                  </a>
                </div>
              </div>
            </div>

            <div className="px-5 py-3.5 border-t border-slate-200 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-900/70 flex justify-end pb-safe">
              <button
                type="button"
                onClick={() => setShowAndroidModal(false)}
                className="min-h-[44px] px-5 py-2 text-xs font-semibold rounded-xl bg-slate-900 dark:bg-slate-100 text-white dark:text-slate-900"
              >
                بستن
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Manual Install Guide Modal (when browser blocks beforeinstallprompt inside iframe or on iOS) */}
      {showManualModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="pwa-install-modal-title"
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-950/60 backdrop-blur-sm p-0 sm:p-4"
        >
          <div className="w-full sm:max-w-md bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-t-3xl sm:rounded-2xl overflow-hidden shadow-2xl">
            <div className="px-5 py-4 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between gap-3">
              <h3
                id="pwa-install-modal-title"
                className="text-base font-bold text-slate-900 dark:text-slate-100"
              >
                نصب فلش‌ادین روی گوشی (اپلیکیشن آفلاین PWA)
              </h3>
              <button
                type="button"
                onClick={() => setShowManualModal(false)}
                aria-label="بستن"
                className="min-h-[44px] min-w-[44px] rounded-lg flex items-center justify-center text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-5 space-y-4 text-xs sm:text-sm text-slate-700 dark:text-slate-300 leading-relaxed">
              {isIOS ? (
                <ol className="space-y-2.5 list-decimal list-inside">
                  <li>
                    در مرورگر Safari دکمه <strong>Share</strong> (اشتراک‌گذاری) را بزنید.
                  </li>
                  <li>
                    گزینه <strong>Add to Home Screen</strong> را انتخاب کنید تا آیکون فلش‌ادین روی صفحه اصلی نصب شود.
                  </li>
                  <li className="text-amber-700 dark:text-amber-400">
                    توجه: آیفون (iOS) از WebUSB پشتیبانی نمی‌کند؛ برای فلش واقعی با کابل OTG از گوشی اندروید و Chrome استفاده کنید.
                  </li>
                </ol>
              ) : (
                <ol className="space-y-2.5 list-decimal list-inside">
                  <li>
                    لینک مستقیم اپلیکیشن را در یک تب مستقل در مرورگر <strong>Google Chrome</strong> گوشی اندروید باز کنید.
                  </li>
                  <li>
                    از منوی سه‌نقطه بالای Chrome گزینه <strong>Install app</strong> یا <strong>Add to Home screen</strong> را بزنید.
                  </li>
                  <li>
                    اپلیکیشن همراه با درایور داخلی <span className="font-mono" dir="ltr">Samsung CDC-ACM</span> روی گوشی شما نصب می‌شود و حتی به صورت آفلاین هم اجرا می‌گردد.
                  </li>
                </ol>
              )}

              {currentUrl && (
                <div className="pt-2">
                  <a
                    href={currentUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="min-h-[44px] w-full px-4 py-2 text-xs font-semibold rounded-xl border border-blue-200 dark:border-blue-800 bg-blue-50 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 hover:bg-blue-100 dark:hover:bg-blue-900/50 transition-colors flex items-center justify-center gap-2"
                  >
                    <ExternalLink className="w-4 h-4 shrink-0" />
                    <span>باز کردن در تب مستقل مرورگر</span>
                  </a>
                </div>
              )}
            </div>

            <div className="px-5 py-3.5 border-t border-slate-200 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-900/70 flex justify-end pb-safe">
              <button
                type="button"
                onClick={() => setShowManualModal(false)}
                className="min-h-[44px] px-5 py-2 text-xs font-semibold rounded-xl bg-slate-900 dark:bg-slate-100 text-white dark:text-slate-900"
              >
                متوجه شدم
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}

export function OfflineBanner() {
  const isOnline = useOnlineStatus();
  if (isOnline) return null;

  return (
    <div className="bg-amber-500 text-slate-950 px-4 py-2 text-xs font-semibold flex items-center justify-center gap-2">
      <WifiOff className="w-4 h-4 shrink-0" />
      <span>حالت آفلاین فعال است — موتور فلش WebUSB و درایور داخلی بدون نیاز به اینترنت آماده به کار هستند.</span>
    </div>
  );
}
