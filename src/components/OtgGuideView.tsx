import { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Cable,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Smartphone,
  XCircle,
} from 'lucide-react';
import { inspectWebUsbCapabilities } from '../protocol/odinWebUsb';
import { AppInstallCard } from './AppInstallCard';

type DeviceGeneration = 'modern-usbc' | 'bixby' | 'home-button';

const DOWNLOAD_MODE_STEPS: Record<
  DeviceGeneration,
  { label: string; models: string; steps: string[] }
> = {
  'modern-usbc': {
    label: 'مدل‌های جدید (بدون دکمه Bixby)',
    models: 'سری S20 تا S25، سری A3x/A5x/A7x، سری Z Fold/Flip، Note 10 به بعد',
    steps: [
      'گوشی مقصد را به طور کامل خاموش کنید (Power Off) و ۵ ثانیه صبر کنید.',
      'کابل USB-C به USB-C (یا مبدل OTG + کابل دیتا) را به گوشی میزبان (همین گوشی) وصل کنید.',
      'روی گوشی مقصد، هر دو دکمه «ولوم بالا + ولوم پایین» را همزمان نگه دارید و در همان حال سر دیگر کابل USB را به گوشی مقصد وصل کنید.',
      'پس از ظاهر شدن صفحه هشدار آبی/فیروزه‌ای، یک‌بار دکمه «ولوم بالا» را فشار دهید تا وارد Downloading... شوید.',
      'در این برنامه دکمه «اتصال USB» را بزنید و دستگاه Samsung را از لیست مرورگر انتخاب کنید.',
    ],
  },
  bixby: {
    label: 'مدل‌های دارای دکمه Bixby',
    models: 'سری S8، S9، S10، Note 8 و Note 9',
    steps: [
      'گوشی مقصد را به طور کامل خاموش کنید.',
      'دکمه‌های «ولوم پایین + Bixby» را همزمان نگه دارید و کابل USB متصل به گوشی میزبان را وصل کنید (در S8/Note 8 دکمه پاور را نیز همراه آن نگه دارید).',
      'در صفحه هشدار، یک‌بار دکمه «ولوم بالا» را برای تایید ورود به Download Mode بزنید.',
      'سپس در فلش‌ادین دکمه «اتصال USB» را بزنید و دسترسی USB را تایید کنید.',
    ],
  },
  'home-button': {
    label: 'مدل‌های قدیمی با دکمه فیزیکی Home',
    models: 'سری S7 و قدیمی‌تر، سری J و A کلاسیک',
    steps: [
      'گوشی مقصد را به طور کامل خاموش کنید.',
      'سه دکمه «ولوم پایین + Home + پاور» را همزمان نگه دارید تا صفحه هشدار ظاهر شود.',
      'دکمه‌ها را رها کنید و یک‌بار «ولوم بالا» را بزنید.',
      'گوشی مقصد را با مبدل OTG و کابل Micro-USB دیتا به گوشی میزبان متصل کرده و «اتصال USB» را لمس کنید.',
    ],
  },
};

const FAQ_ITEMS = [
  {
    q: 'تفاوت فایل CSC و HOME_CSC چیست؟',
    a: 'اگر می‌خواهید اندروید گوشی مقصد را آپدیت کنید و عکس‌ها، برنامه‌ها و اطلاعات کاربر پاک نشود، حتماً فایل HOME_CSC را در اسلات CSC قرار دهید. انتخاب فایل CSC معمولی باعث ریست فکتوری کامل (پاک شدن تمام اطلاعات) می‌شود.',
  },
  {
    q: 'چرا گوشی مقصد در پنجره اتصال USB پیدا نمی‌شود؟',
    a: 'سه دلیل رایج دارد: ۱) کابل فقط مخصوص شارژ است و سیم‌های دیتا ندارد؛ ۲) قابلیت OTG در تنظیمات گوشی میزبان (در برخی گوشی‌های شیائومی/اوپو/ریلمی) خاموش است؛ ۳) گوشی مقصد هنوز وارد صفحه Downloading نشده است.',
  },
  {
    q: 'آیا گوشی میزبان نیاز به روت (Root) دارد؟',
    a: 'خیر. مرورگر Google Chrome در اندروید از طریق رابط استاندارد WebUSB و درایور USB Host سیستم‌عامل اندروید مستقیماً با پورت OTG ارتباط برقرار می‌کند و هیچ نیازی به روت نیست.',
  },
  {
    q: 'خطای Unable to claim interface یا SecurityError یعنی چه؟',
    a: 'اگر برنامه دیگری در گوشی (مانند مدیریت فایل OTG) پورت USB را در اختیار گرفته، آن را ببندید و کابل را جدا و دوباره وصل کنید. اگر پیام SecurityError دیدید، به این معناست که صفحه در محیط محدود (iframe) باز شده و باید لینک را مستقیماً در تب جدید Google Chrome باز کنید.',
  },
];

export function OtgGuideView() {
  const [selectedGen, setSelectedGen] = useState<DeviceGeneration>('modern-usbc');
  const [openFaq, setOpenFaq] = useState<number | null>(0);
  const [imgError, setImgError] = useState(false);

  const capabilities = useMemo(() => inspectWebUsbCapabilities(), []);
  const activeGuide = DOWNLOAD_MODE_STEPS[selectedGen];

  return (
    <div className="max-w-5xl mx-auto space-y-6">
      <AppInstallCard />

      {/* Hero Split: Connection Visual + Live Device Readiness Check */}
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden grid grid-cols-1 lg:grid-cols-12 items-stretch">
        <div className="lg:col-span-6 p-6 flex flex-col justify-between gap-5">
          <div className="space-y-3">
            <h1 className="text-xl sm:text-2xl font-bold text-slate-900 dark:text-slate-100 leading-snug text-balance">
              راهنمای فلش گوشی با گوشی از طریق کابل OTG و WebUSB
            </h1>
            <p className="text-sm text-slate-600 dark:text-slate-400 leading-relaxed">
              با استفاده از یک کابل USB-C به USB-C (یا مبدل OTG) و مرورگر Chrome روی گوشی میزبان، می‌توانید بدون نیاز به لپ‌تاپ یا درایور ویندوز، فریمور رسمی سامسونگ را روی گوشی دوم فلش کنید.
            </p>
          </div>

          {/* Live Browser / Host Diagnostics */}
          <div className="pt-4 border-t border-slate-100 dark:border-slate-800 space-y-2.5">
            <div className="text-xs font-semibold text-slate-700 dark:text-slate-300">
              بررسی خودکار آمادگی دستگاه میزبان (همین مرورگر)
            </div>
            <ul className="space-y-2 text-xs">
              <li className="flex items-center gap-2 text-slate-700 dark:text-slate-300">
                {capabilities.hasWebUsb ? (
                  <CheckCircle2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400 shrink-0" />
                ) : (
                  <XCircle className="w-4 h-4 text-red-600 dark:text-red-400 shrink-0" />
                )}
                <span>
                  رابط سخت‌افزاری WebUSB:{' '}
                  <strong className="font-semibold">
                    {capabilities.hasWebUsb ? 'پشتیبانی می‌شود' : 'پشتیبانی نمی‌شود'}
                  </strong>
                </span>
              </li>
              <li className="flex items-center gap-2 text-slate-700 dark:text-slate-300">
                {capabilities.isSecureContext ? (
                  <CheckCircle2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400 shrink-0" />
                ) : (
                  <XCircle className="w-4 h-4 text-red-600 dark:text-red-400 shrink-0" />
                )}
                <span>
                  بستر امن HTTPS:{' '}
                  <strong className="font-semibold">
                    {capabilities.isSecureContext ? 'فعال' : 'غیرفعال'}
                  </strong>
                </span>
              </li>
              <li className="flex items-start gap-2 text-slate-600 dark:text-slate-400">
                {capabilities.isInIframe ? (
                  <AlertTriangle className="w-4 h-4 text-amber-600 dark:text-amber-400 shrink-0 mt-0.5" />
                ) : (
                  <CheckCircle2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400 shrink-0 mt-0.5" />
                )}
                <span className="leading-relaxed">{capabilities.browserHint}</span>
              </li>
            </ul>
          </div>
        </div>

        <div className="lg:col-span-6 bg-slate-100 dark:bg-slate-800 relative min-h-[220px]">
          {!imgError ? (
            <img
              src="/src/assets/images/otg_phone_connection_diagram_1795064179160.jpg"
              alt="اتصال دو گوشی هوشمند با کابل USB-C OTG برای فلش فریمور"
              referrerPolicy="no-referrer"
              onError={() => setImgError(true)}
              className="w-full h-full object-cover"
            />
          ) : (
            <div className="w-full h-full min-h-[240px] flex flex-col items-center justify-center p-6 text-slate-500 dark:text-slate-400 gap-3">
              <div className="flex items-center gap-4">
                <Smartphone className="w-10 h-10" />
                <Cable className="w-8 h-8 text-blue-600 dark:text-blue-400" />
                <Smartphone className="w-10 h-10" />
              </div>
              <span className="text-xs font-medium">اتصال مستقیم گوشی میزبان به گوشی مقصد با کابل USB-C OTG</span>
            </div>
          )}
        </div>
      </section>

      {/* Download Mode Step-by-Step Selector */}
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h2 className="text-base font-bold text-slate-900 dark:text-slate-100">
              مراحل ورود گوشی مقصد به Download Mode
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
              نسل گوشی سامسونگ مقصد را انتخاب کنید تا ترکیب دکمه‌های دقیق نمایش داده شود.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-1 p-1 rounded-xl bg-slate-100 dark:bg-slate-800">
            {(Object.keys(DOWNLOAD_MODE_STEPS) as DeviceGeneration[]).map((gen) => (
              <button
                key={gen}
                type="button"
                onClick={() => setSelectedGen(gen)}
                className={`min-h-[38px] px-3 py-1.5 text-xs font-medium rounded-lg transition-colors whitespace-nowrap ${
                  selectedGen === gen
                    ? 'bg-white dark:bg-slate-900 text-blue-700 dark:text-blue-400 shadow-sm font-semibold'
                    : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100'
                }`}
              >
                {DOWNLOAD_MODE_STEPS[gen].label}
              </button>
            ))}
          </div>
        </div>

        <div className="p-5 space-y-4">
          <div className="text-xs text-slate-500 dark:text-slate-400">
            مدل‌های تحت پوشش:{' '}
            <span className="text-slate-800 dark:text-slate-200 font-medium">
              {activeGuide.models}
            </span>
          </div>

          <ol className="space-y-3">
            {activeGuide.steps.map((step, idx) => (
              <li
                key={idx}
                className="flex items-start gap-3 text-sm text-slate-800 dark:text-slate-200 leading-relaxed"
              >
                <span className="w-6 h-6 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 font-mono text-xs font-bold flex items-center justify-center shrink-0 mt-0.5 tabular-nums">
                  {idx + 1}
                </span>
                <span>{step}</span>
              </li>
            ))}
          </ol>
        </div>
      </section>

      {/* Troubleshooting Accordion */}
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800">
          <h2 className="text-base font-bold text-slate-900 dark:text-slate-100">
            نکات ایمنی و عیب‌یابی رایج
          </h2>
        </div>

        <div className="divide-y divide-slate-100 dark:divide-slate-800">
          {FAQ_ITEMS.map((item, idx) => {
            const isOpen = openFaq === idx;
            return (
              <div key={idx}>
                <button
                  type="button"
                  onClick={() => setOpenFaq(isOpen ? null : idx)}
                  className="w-full min-h-[52px] px-5 py-3.5 text-right flex items-center justify-between gap-4 hover:bg-slate-50 dark:hover:bg-slate-800/40 transition-colors"
                >
                  <span className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                    {item.q}
                  </span>
                  {isOpen ? (
                    <ChevronUp className="w-4 h-4 text-slate-400 shrink-0" />
                  ) : (
                    <ChevronDown className="w-4 h-4 text-slate-400 shrink-0" />
                  )}
                </button>
                {isOpen && (
                  <div className="px-5 pb-4 text-xs sm:text-sm text-slate-600 dark:text-slate-400 leading-relaxed">
                    {item.a}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
