import { useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  Cable,
  CheckCircle2,
  Copy,
  Cpu,
  Download,
  FlaskConical,
  Loader2,
  Radar,
  RefreshCw,
  Trash2,
  XCircle,
} from 'lucide-react';
import {
  ConnectionStatus,
  DeviceConnectionState,
  LogEntry,
  PitData,
} from '../types/odin';
import { WebUSBDevice } from '../protocol/odinWebUsb';
import { formatHexId } from '../utils/formatters';

interface DeviceStatusPanelProps {
  connection: DeviceConnectionState;
  pit: PitData | null;
  logs: LogEntry[];
  isReadingPit: boolean;
  authorizedDevices: WebUSBDevice[];
  onConnectUsb: () => void;
  onConnectUsbUnfiltered: () => void;
  onConnectAuthorizedDevice: (device: WebUSBDevice) => void;
  onRefreshAuthorizedDevices: () => void;
  onEnterPracticeMode: () => void;
  onReadPit: () => void;
  onCoreReboot: (target: '' | 'download' | 'bootloader') => void;
  onOpenAdbFastbootTab: () => void;
  onClearLogs: () => void;
}

export function DeviceStatusPanel({
  connection,
  pit,
  logs,
  isReadingPit,
  authorizedDevices,
  onConnectUsb,
  onConnectUsbUnfiltered,
  onConnectAuthorizedDevice,
  onRefreshAuthorizedDevices,
  onEnterPracticeMode,
  onReadPit,
  onCoreReboot,
  onOpenAdbFastbootTab,
  onClearLogs,
}: DeviceStatusPanelProps) {
  const logEndRef = useRef<HTMLDivElement | null>(null);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    logEndRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }, [logs.length]);

  const handleCopyLogs = async () => {
    const text = logs
      .map((l) => `[${l.timestamp}] [${l.level.toUpperCase()}] ${l.message}${l.detail ? ` — ${l.detail}` : ''}`)
      .join('\n');
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      // Clipboard blocked in restricted context
    }
  };

  const handleExportLogs = () => {
    const text = logs
      .map((l) => `[${l.timestamp}] [${l.level.toUpperCase()}] ${l.message}${l.detail ? ` — ${l.detail}` : ''}`)
      .join('\n');
    const blob = new Blob([text], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `flashodin-log-${new Date().toISOString().slice(0, 19).replace(/:/g, '-')}.txt`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const statusPresentation = (() => {
    switch (connection.status) {
      case ConnectionStatus.PASS:
        return {
          bannerClass:
            'bg-emerald-600 text-white border-emerald-700 dark:bg-emerald-600 dark:border-emerald-500',
          code: 'PASS!',
          label: 'فلش با موفقیت کامل شد',
          Icon: CheckCircle2,
        };
      case ConnectionStatus.FAIL:
        return {
          bannerClass:
            'bg-red-600 text-white border-red-700 dark:bg-red-600 dark:border-red-500',
          code: 'FAIL!',
          label: 'عملیات با خطا متوقف شد',
          Icon: XCircle,
        };
      case ConnectionStatus.FLASHING:
        return {
          bannerClass:
            'bg-blue-700 text-white border-blue-800 dark:bg-blue-600 dark:border-blue-500',
          code: 'FLASHING',
          label: 'در حال ارسال فریمور به گوشی مقصد',
          Icon: Loader2,
        };
      case ConnectionStatus.CONNECTING:
      case ConnectionStatus.HANDSHAKING:
        return {
          bannerClass:
            'bg-amber-500 text-slate-950 border-amber-600 dark:bg-amber-500 dark:border-amber-400',
          code: 'HANDSHAKE',
          label: 'در حال دست‌دهی ODIN / LOKE',
          Icon: Loader2,
        };
      case ConnectionStatus.CONNECTED:
        return {
          bannerClass:
            'bg-sky-50 text-sky-950 border-sky-300 dark:bg-sky-950/60 dark:text-sky-100 dark:border-sky-800',
          code: connection.comSlotLabel || 'ID:USB-1',
          label:
            connection.mode === 'practice'
              ? 'متصل (حالت آزمایشی بدون ریسک)'
              : connection.activeProtocol === 'adb'
              ? 'متصل از طریق هسته ADB (USB Debugging)'
              : connection.activeProtocol === 'fastboot'
              ? 'متصل از طریق هسته Fastboot'
              : 'متصل و آماده فلش ادین (Odin)',
          Icon: CheckCircle2,
        };
      default:
        return {
          bannerClass:
            'bg-slate-100 text-slate-700 border-slate-200 dark:bg-slate-900 dark:text-slate-300 dark:border-slate-800',
          code: 'NO DEVICE',
          label: 'گوشی مقصد متصل نیست',
          Icon: Cable,
        };
    }
  })();

  const StatusIcon = statusPresentation.Icon;
  const isSpinning =
    connection.status === ConnectionStatus.FLASHING ||
    connection.status === ConnectionStatus.CONNECTING ||
    connection.status === ConnectionStatus.HANDSHAKING;

  return (
    <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden flex flex-col">
      {/* Classic Odin-Inspired Hardware State Readout */}
      <div className="p-5 border-b border-slate-200 dark:border-slate-800">
        <div className="flex items-center justify-between gap-3 mb-4">
          <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
            وضعیت گوشی مقصد (ID:COM)
          </h2>
          {connection.mode !== 'disconnected' && (
            <span className="text-xs font-mono tabular-nums text-slate-500 dark:text-slate-400" dir="ltr">
              {connection.mode === 'practice' ? 'SIM-LAB' : `${formatHexId(connection.vendorId)}:${formatHexId(connection.productId)}`}
            </span>
          )}
        </div>

        <div
          className={`rounded-xl border px-4 py-3.5 flex items-center justify-between gap-3 transition-colors ${statusPresentation.bannerClass}`}
        >
          <div className="flex items-center gap-3 min-w-0">
            <StatusIcon className={`w-5 h-5 shrink-0 ${isSpinning ? 'animate-spin' : ''}`} />
            <div className="min-w-0">
              <div className="text-sm font-semibold truncate">{statusPresentation.label}</div>
              {connection.mode !== 'disconnected' && (
                <div className="text-xs opacity-90 truncate mt-0.5">
                  {connection.usbDeviceName}
                </div>
              )}
            </div>
          </div>
          <span className="font-mono text-sm font-bold tracking-wider tabular-nums shrink-0" dir="ltr">
            {statusPresentation.code}
          </span>
        </div>

        {/* Device Technical Details (Unboxed clean metadata) */}
        {connection.mode !== 'disconnected' ? (
          <div className="mt-4 pt-4 border-t border-slate-100 dark:border-slate-800 space-y-3">
            <dl className="grid grid-cols-2 gap-x-4 gap-y-2.5 text-xs">
              <div>
                <dt className="text-slate-500 dark:text-slate-400">سازنده / مدل</dt>
                <dd className="font-medium text-slate-900 dark:text-slate-100 mt-0.5 truncate" dir="ltr">
                  {connection.manufacturerName || 'Samsung'} · {connection.usbDeviceName}
                </dd>
              </div>
              <div>
                <dt className="text-slate-500 dark:text-slate-400">نسخه پروتکل</dt>
                <dd className="font-mono text-slate-900 dark:text-slate-100 mt-0.5 tabular-nums" dir="ltr">
                  {connection.protocolVersion}
                </dd>
              </div>
              <div>
                <dt className="text-slate-500 dark:text-slate-400">جدول پارتیشن (PIT)</dt>
                <dd className="font-medium text-slate-900 dark:text-slate-100 mt-0.5 tabular-nums">
                  {pit ? `${pit.entryCount} پارتیشن خوانده شده` : 'هنوز خوانده نشده'}
                </dd>
              </div>
              <div>
                <dt className="text-slate-500 dark:text-slate-400">بافر انتقال USB</dt>
                <dd className="font-mono text-slate-900 dark:text-slate-100 mt-0.5 tabular-nums" dir="ltr">
                  {Math.round(connection.maxPacketSize / 1024)} KB
                </dd>
              </div>
              <div className="col-span-2">
                <dt className="text-slate-500 dark:text-slate-400">درایور فعال USB</dt>
                <dd className="font-mono text-slate-900 dark:text-slate-100 mt-0.5 truncate" dir="ltr">
                  {connection.driverName} · {connection.driverProfile}
                </dd>
              </div>
            </dl>

            <div className="pt-1 flex flex-wrap items-center gap-2">
              {connection.activeProtocol === 'odin' && (
                <button
                  type="button"
                  onClick={onReadPit}
                  disabled={isReadingPit || connection.status === ConnectionStatus.FLASHING}
                  className="min-h-[44px] flex-1 px-3.5 py-2 text-xs font-semibold rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/70 text-slate-800 dark:text-slate-100 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50 transition-colors flex items-center justify-center gap-2 whitespace-nowrap"
                >
                  {isReadingPit ? (
                    <Loader2 className="w-4 h-4 animate-spin" />
                  ) : (
                    <Cpu className="w-4 h-4" />
                  )}
                  <span>{pit ? 'بروزرسانی PIT از گوشی' : 'خواندن جدول PIT از گوشی'}</span>
                </button>
              )}

              {connection.activeProtocol === 'adb' && (
                <div className="w-full grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => onCoreReboot('download')}
                    className="min-h-[44px] sm:col-span-2 px-3.5 py-2 text-xs font-semibold rounded-lg bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white transition-colors"
                  >
                    انتقال خودکار به Download Mode (برای فلش ادین)
                  </button>
                  <button
                    type="button"
                    onClick={() => onCoreReboot('bootloader')}
                    className="min-h-[42px] px-3 py-2 text-xs font-medium rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
                  >
                    انتقال به Fastboot
                  </button>
                  <button
                    type="button"
                    onClick={onOpenAdbFastbootTab}
                    className="min-h-[42px] px-3 py-2 text-xs font-medium rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
                  >
                    باز کردن ترمینال ADB
                  </button>
                </div>
              )}

              {connection.activeProtocol === 'fastboot' && (
                <div className="w-full grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={onOpenAdbFastbootTab}
                    className="min-h-[44px] px-3.5 py-2 text-xs font-semibold rounded-lg bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white transition-colors"
                  >
                    باز کردن فلشر Fastboot
                  </button>
                  <button
                    type="button"
                    onClick={() => onCoreReboot('')}
                    className="min-h-[44px] px-3 py-2 text-xs font-medium rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
                  >
                    ریبوت سیستم
                  </button>
                </div>
              )}
            </div>
          </div>
        ) : (
          <div className="mt-4 space-y-3">
            <p className="text-xs leading-relaxed text-slate-600 dark:text-slate-400">
              هسته شناسایی یکپارچه، گوشی مقصد را به‌صورت خودکار در حالت‌های <span className="font-mono text-slate-800 dark:text-slate-200" dir="ltr">Download Mode (Odin)</span>، <span className="font-mono text-slate-800 dark:text-slate-200" dir="ltr">ADB</span> و <span className="font-mono text-slate-800 dark:text-slate-200" dir="ltr">Fastboot</span> تشخیص می‌دهد.
            </p>

            {/* Auto-detected previously authorized WebUSB devices */}
            {authorizedDevices.length > 0 && (
              <div className="p-3 rounded-xl border border-sky-200 dark:border-sky-900/60 bg-sky-50/70 dark:bg-sky-950/30 space-y-2">
                <div className="flex items-center justify-between gap-2 text-xs font-semibold text-sky-900 dark:text-sky-200">
                  <span>دستگاه USB شناسایی‌شده ({authorizedDevices.length})</span>
                  <button
                    type="button"
                    onClick={onRefreshAuthorizedDevices}
                    className="p-1 text-sky-700 dark:text-sky-300 hover:bg-sky-100 dark:hover:bg-sky-900/40 rounded"
                    title="بررسی مجدد پورت OTG"
                  >
                    <RefreshCw className="w-3.5 h-3.5" />
                  </button>
                </div>
                {authorizedDevices.map((dev, idx) => (
                  <button
                    key={`${dev.vendorId}-${dev.productId}-${idx}`}
                    type="button"
                    onClick={() => onConnectAuthorizedDevice(dev)}
                    className="w-full min-h-[42px] px-3 py-2 text-xs rounded-lg bg-white dark:bg-slate-900 border border-sky-200 dark:border-sky-800 hover:border-blue-500 flex items-center justify-between gap-2 transition-colors"
                  >
                    <span className="font-medium text-slate-900 dark:text-slate-100 truncate">
                      {dev.productName || 'دستگاه USB متصل'}
                    </span>
                    <span className="font-mono text-[11px] text-blue-700 dark:text-blue-400 shrink-0" dir="ltr">
                      {formatHexId(dev.vendorId)}:{formatHexId(dev.productId)}
                    </span>
                  </button>
                ))}
              </div>
            )}

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              <button
                type="button"
                onClick={onConnectUsb}
                className="min-h-[44px] px-3.5 py-2 text-xs font-semibold rounded-lg bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white transition-colors flex items-center justify-center gap-2 whitespace-nowrap"
              >
                <Cable className="w-4 h-4 shrink-0" />
                <span>اتصال هوشمند USB</span>
              </button>
              <button
                type="button"
                onClick={onConnectUsbUnfiltered}
                className="min-h-[44px] px-3.5 py-2 text-xs font-semibold rounded-lg border border-blue-200 dark:border-blue-800 bg-blue-50/70 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 hover:bg-blue-100 dark:hover:bg-blue-900/50 transition-colors flex items-center justify-center gap-2 whitespace-nowrap"
              >
                <Radar className="w-4 h-4 shrink-0" />
                <span>اسکن بدون فیلتر (همه USBها)</span>
              </button>
            </div>

            <button
              type="button"
              onClick={onEnterPracticeMode}
              className="w-full min-h-[42px] px-3.5 py-2 text-xs font-medium rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800/60 text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors flex items-center justify-center gap-2 whitespace-nowrap"
            >
              <FlaskConical className="w-4 h-4 shrink-0" />
              <span>تست در حالت آزمایشی (بدون کابل)</span>
            </button>
          </div>
        )}

        {connection.errorMessage && (
          <div className="mt-3 space-y-2.5">
            <div className="p-3 rounded-lg border border-red-200 dark:border-red-900/60 bg-red-50 dark:bg-red-950/40 text-xs text-red-800 dark:text-red-200 flex items-start gap-2.5">
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 text-red-600 dark:text-red-400" />
              <span className="leading-relaxed">{connection.errorMessage}</span>
            </div>

            {connection.mode === 'disconnected' && (
              <div className="p-3 rounded-lg border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900/80 text-[11px] text-slate-600 dark:text-slate-400 space-y-1.5 leading-relaxed">
                <div className="font-semibold text-slate-800 dark:text-slate-200">
                  چک‌لیست سریع اگر گوشی در لیست USB ظاهر نشد:
                </div>
                <p>۱. در تنظیمات گوشی میزبان (به‌ویژه شیائومی/پوکو/اوپو/ریلمی) گزینه <strong>OTG</strong> را روشن کنید.</p>
                <p>۲. در اتصال کابل USB-C به USB-C، نوار اعلان گوشی میزبان را پایین بکشید و در بخش USB گزینه <strong>این دستگاه (This device)</strong> را انتخاب کنید یا از مبدل OTG استفاده نمایید.</p>
                <p>۳. روی گوشی مقصد پس از صفحه هشدار آبی، حتماً یک‌بار <strong>ولوم بالا</strong> بزنید تا عبارت <span className="font-mono" dir="ltr">Downloading...</span> دیده شود.</p>
                <p>۴. با دکمه <strong>«اسکن بدون فیلتر»</strong> دوباره امتحان کنید تا مطمئن شوید کابل فقط مخصوص شارژ نیست.</p>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Live Odin Protocol Console Log */}
      <div className="flex-1 flex flex-col min-h-[260px] lg:min-h-[340px]">
        <div className="px-5 py-3 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between gap-2 bg-slate-50/70 dark:bg-slate-900/60">
          <div className="flex items-center gap-2 text-xs font-semibold text-slate-700 dark:text-slate-300">
            <span>گزارش عملیات پروتکل</span>
            <span aria-hidden="true" className="text-slate-400">·</span>
            <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400">
              {logs.length} رویداد
            </span>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={handleCopyLogs}
              disabled={logs.length === 0}
              title="کپی گزارش"
              className="min-h-[36px] min-w-[36px] px-2 text-xs text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 disabled:opacity-40 rounded-md hover:bg-slate-200/70 dark:hover:bg-slate-800 flex items-center justify-center gap-1 transition-colors"
            >
              <Copy className="w-3.5 h-3.5" />
              {copied && <span className="text-[11px]">کپی شد</span>}
            </button>
            <button
              type="button"
              onClick={handleExportLogs}
              disabled={logs.length === 0}
              title="ذخیره فایل متنی گزارش"
              className="min-h-[36px] min-w-[36px] text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 disabled:opacity-40 rounded-md hover:bg-slate-200/70 dark:hover:bg-slate-800 flex items-center justify-center transition-colors"
            >
              <Download className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              onClick={onClearLogs}
              disabled={logs.length === 0}
              title="پاک کردن گزارش"
              className="min-h-[36px] min-w-[36px] text-slate-600 dark:text-slate-400 hover:text-red-600 dark:hover:text-red-400 disabled:opacity-40 rounded-md hover:bg-slate-200/70 dark:hover:bg-slate-800 flex items-center justify-center transition-colors"
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        <div className="flex-1 max-h-[320px] lg:max-h-[420px] overflow-y-auto p-4 bg-slate-950 text-slate-200 font-mono text-xs space-y-2">
          {logs.length === 0 ? (
            <div className="text-slate-500 font-sans text-xs py-6 text-center">
              هنوز رویدادی ثبت نشده است. دستگاه را متصل کنید یا فایل فریمور را بارگذاری نمایید.
            </div>
          ) : (
            logs.map((entry) => {
              const colorClass =
                entry.level === 'success'
                  ? 'text-emerald-400'
                  : entry.level === 'error'
                  ? 'text-red-400'
                  : entry.level === 'warn'
                  ? 'text-amber-300'
                  : entry.level === 'protocol'
                  ? 'text-sky-400'
                  : 'text-slate-200';

              return (
                <div key={entry.id} className="leading-relaxed">
                  <div className="flex items-start gap-2">
                    <span className="text-slate-500 tabular-nums shrink-0" dir="ltr">
                      [{entry.timestamp}]
                    </span>
                    <span className={`font-sans ${colorClass} break-words`}>
                      {entry.message}
                    </span>
                  </div>
                  {entry.detail && (
                    <div className="pr-16 text-[11px] text-slate-400 font-sans mt-0.5">
                      {entry.detail}
                    </div>
                  )}
                </div>
              );
            })
          )}
          <div ref={logEndRef} />
        </div>
      </div>
    </section>
  );
}
