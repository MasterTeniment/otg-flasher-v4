import { AlertTriangle, FlaskConical, Moon, Sun } from 'lucide-react';
import { ConnectionMode, OdinOptions } from '../types/odin';

interface OdinOptionsViewProps {
  options: OdinOptions;
  onChangeOptions: (next: OdinOptions) => void;
  theme: 'light' | 'dark';
  onToggleTheme: () => void;
  connectionMode: ConnectionMode;
  onEnterPracticeMode: () => void;
  onDisconnect: () => void;
}

interface ToggleRowProps {
  id: string;
  title: string;
  description: string;
  checked: boolean;
  danger?: boolean;
  onChange: (checked: boolean) => void;
}

function OptionToggleRow({
  id,
  title,
  description,
  checked,
  danger,
  onChange,
}: ToggleRowProps) {
  return (
    <div className="p-4 sm:px-5 flex items-start justify-between gap-4">
      <label htmlFor={id} className="cursor-pointer space-y-1">
        <div className="text-sm font-semibold text-slate-900 dark:text-slate-100 flex items-center gap-2">
          <span>{title}</span>
          {danger && (
            <span className="text-xs font-medium text-red-600 dark:text-red-400">
              (پرریسک)
            </span>
          )}
        </div>
        <p className="text-xs text-slate-500 dark:text-slate-400 leading-relaxed max-w-2xl">
          {description}
        </p>
      </label>

      <button
        id={id}
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`relative mt-0.5 inline-flex h-7 w-12 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600 ${
          checked
            ? danger
              ? 'bg-red-600'
              : 'bg-blue-700 dark:bg-blue-600'
            : 'bg-slate-300 dark:bg-slate-700'
        }`}
      >
        <span
          aria-hidden="true"
          className={`pointer-events-none inline-block h-6 w-6 rounded-full bg-white shadow-sm transition-transform ${
            checked ? '-translate-x-5' : 'translate-x-0'
          }`}
        />
      </button>
    </div>
  );
}

export function OdinOptionsView({
  options,
  onChangeOptions,
  theme,
  onToggleTheme,
  connectionMode,
  onEnterPracticeMode,
  onDisconnect,
}: OdinOptionsViewProps) {
  const update = <K extends keyof OdinOptions>(key: K, value: OdinOptions[K]) => {
    onChangeOptions({ ...options, [key]: value });
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      {/* Core Odin Protocol Flags */}
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800">
          <h1 className="text-lg font-bold text-slate-900 dark:text-slate-100">
            تنظیمات پروتکل ادین (Odin Options)
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            این پارامترها مستقیماً در بسته‌های نشست پروتکل Loke و انتقال WebUSB اعمال می‌شوند.
          </p>
        </div>

        <div className="divide-y divide-slate-100 dark:divide-slate-800">
          <OptionToggleRow
            id="opt-auto-reboot"
            title="راه‌اندازی مجدد خودکار (Auto Reboot)"
            description="پس از پایان موفق انتقال فریمور، فرمان 0x67 Reboot ارسال می‌شود تا گوشی مقصد به صورت خودکار ریستارت و وارد سیستم‌عامل شود."
            checked={options.autoReboot}
            onChange={(val) => update('autoReboot', val)}
          />

          <OptionToggleRow
            id="opt-freset"
            title="بازنشانی زمان‌سنج کارخانه (F. Reset Time)"
            description="زمان‌سنج ریست فکتوری داخلی بوت‌لودر پس از پایان عملیات بازنشانی می‌شود. روشن بودن این گزینه در فلش‌های استاندارد توصیه می‌شود."
            checked={options.fResetTime}
            onChange={(val) => update('fResetTime', val)}
          />

          <OptionToggleRow
            id="opt-verify-headers"
            title="اعتبارسنجی هدر TAR و امضای MD5 پیش از ارسال"
            description="قبل از باز کردن کانال نوشتن، ساختار هدرهای ۵۱۲ بایتی USTAR و فوتر MD5 بررسی می‌شود تا از فلش فایل خراب جلوگیری گردد."
            checked={options.verifyArchiveHeaders}
            onChange={(val) => update('verifyArchiveHeaders', val)}
          />

          <OptionToggleRow
            id="opt-show-all-usb"
            title="نمایش تمام دستگاه‌های USB در پنجره انتخاب"
            description="به صورت پیش‌فرض فقط شناسه سامسونگ (VID 0x04E8) فیلتر می‌شود. اگر گوشی شما با شناسه متفاوتی در حالت Download ظاهر می‌شود این گزینه را فعال کنید."
            checked={options.showAllUsbDevices}
            onChange={(val) => update('showAllUsbDevices', val)}
          />

          <OptionToggleRow
            id="opt-repartition"
            title="پارتیشن‌بندی مجدد (Re-Partition)"
            description="فقط زمانی فعال کنید که فایل PIT اختصاصی همان مدل گوشی را بارگذاری کرده باشید. استفاده نادرست می‌تواند جدول پارتیشن گوشی را خراب کند."
            checked={options.rePartition}
            danger
            onChange={(val) => update('rePartition', val)}
          />

          <OptionToggleRow
            id="opt-nand-erase"
            title="پاکسازی کامل حافظه (Nand Erase All)"
            description="تمام حافظه داخلی (شامل پارتیشن‌های سیستمی و کاربر) را پیش از فلش پاک می‌کند. برای فلش‌های معمولی و آپدیت رام، این گزینه را خاموش بگذارید."
            checked={options.nandErase}
            danger
            onChange={(val) => update('nandErase', val)}
          />
        </div>

        {(options.rePartition || options.nandErase) && (
          <div className="mx-5 my-4 p-3.5 rounded-xl border border-red-200 dark:border-red-900/60 bg-red-50 dark:bg-red-950/30 text-xs text-red-800 dark:text-red-200 flex items-start gap-2.5">
            <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 text-red-600 dark:text-red-400" />
            <span>
              شما یک یا چند گزینه پرریسک (Re-Partition یا Nand Erase) را فعال کرده‌اید. پیش از شروع فلش واقعی از سازگاری دقیق فایل PIT و رام با مدل سخت‌افزاری گوشی اطمینان حاصل کنید.
            </span>
          </div>
        )}
      </section>

      {/* USB Transfer Buffer & Interface Preferences */}
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden divide-y divide-slate-100 dark:divide-slate-800">
        <div className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
              اندازه بسته انتقال USB OTG (Chunk Size)
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
              روی کابل‌های OTG ارزان‌قیمت یا طولانی، مقدار ۱۲۸ کیلوبایت پایدارتر است؛ روی کابل‌های USB-C مستقیم باکیفیت، ۵۱۲ یا ۱۰۲۴ کیلوبایت سرعت بیشتری می‌دهد.
            </p>
          </div>
          <div className="flex items-center p-1 rounded-xl bg-slate-100 dark:bg-slate-800 shrink-0 self-start sm:self-center">
            {([128, 512, 1024] as const).map((size) => (
              <button
                key={size}
                type="button"
                onClick={() => update('chunkSizeKb', size)}
                className={`min-h-[38px] px-3.5 py-1.5 text-xs font-mono font-semibold rounded-lg transition-colors whitespace-nowrap ${
                  options.chunkSizeKb === size
                    ? 'bg-white dark:bg-slate-900 text-blue-700 dark:text-blue-400 shadow-sm'
                    : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100'
                }`}
                dir="ltr"
              >
                {size} KB
              </button>
            ))}
          </div>
        </div>

        <div className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
              پوسته ظاهری محیط کار
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
              بین نمای روشن (مناسب نور روز و خوانایی بالا) و نمای تاریک (مناسب محیط‌های کم‌نور) جابجا شوید.
            </p>
          </div>
          <button
            type="button"
            onClick={onToggleTheme}
            className="min-h-[44px] px-4 py-2 text-xs sm:text-sm font-medium rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-100 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors flex items-center gap-2 whitespace-nowrap self-start sm:self-center"
          >
            {theme === 'light' ? (
              <>
                <Moon className="w-4 h-4 shrink-0" />
                <span>تغییر به نمای تاریک</span>
              </>
            ) : (
              <>
                <Sun className="w-4 h-4 shrink-0" />
                <span>تغییر به نمای روشن</span>
              </>
            )}
          </button>
        </div>

        <div className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
              حالت آزمایشی (تست بدون کابل و بدون ریسک)
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
              پیش از اتصال گوشی واقعی، می‌توانید مراحل انتخاب فایل‌های BL/AP/CP/CSC، خواندن جدول PIT و جریان انتقال Odin را در محیط امن آزمایش کنید.
            </p>
          </div>
          {connectionMode === 'practice' ? (
            <button
              type="button"
              onClick={onDisconnect}
              className="min-h-[44px] px-4 py-2 text-xs sm:text-sm font-medium rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-100 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors whitespace-nowrap self-start sm:self-center"
            >
              خروج از حالت آزمایشی
            </button>
          ) : (
            <button
              type="button"
              onClick={onEnterPracticeMode}
              disabled={connectionMode === 'webusb'}
              className="min-h-[44px] px-4 py-2 text-xs sm:text-sm font-semibold rounded-xl border border-blue-200 dark:border-blue-800 bg-blue-50 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 hover:bg-blue-100 dark:hover:bg-blue-900/50 disabled:opacity-40 transition-colors flex items-center gap-2 whitespace-nowrap self-start sm:self-center"
            >
              <FlaskConical className="w-4 h-4 shrink-0" />
              <span>فعال‌سازی حالت آزمایشی</span>
            </button>
          )}
        </div>
      </section>
    </div>
  );
}
