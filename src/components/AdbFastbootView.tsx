import { useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  Cable,
  CheckCircle2,
  FolderOpen,
  HardDriveDownload,
  Loader2,
  Play,
  Power,
  Radar,
  Send,
  Square,
  Terminal,
  Trash2,
  Unplug,
} from 'lucide-react';
import { LogEntry, LogLevel } from '../types/odin';
import {
  FastbootDeviceInfo,
  FastbootFlashProgress,
  FastbootWebUsbSession,
  requestFastbootUsbDevice,
} from '../protocol/fastbootWebUsb';
import {
  AdbDeviceSummary,
  AdbWebUsbSession,
  requestAdbUsbDevice,
} from '../protocol/adbWebUsb';
import { formatBytes, formatSpeed, nowTimestamp } from '../utils/formatters';

type ToolSubMode = 'fastboot' | 'adb';

const COMMON_FASTBOOT_PARTITIONS = [
  'boot',
  'init_boot',
  'recovery',
  'vbmeta',
  'vendor_boot',
  'dtbo',
  'system',
  'super',
  'userdata',
];

const QUICK_ADB_SHELL_COMMANDS: Array<{ label: string; cmd: string }> = [
  { label: 'مدل و بیلد', cmd: 'getprop ro.product.model && getprop ro.build.display.id' },
  { label: 'وضعیت باتری', cmd: 'dumpsys battery | grep -E "level|status|temperature"' },
  { label: 'فضای حافظه', cmd: 'df -h /data' },
  { label: 'بسته‌های کاربر', cmd: 'pm list packages -3 | head -n 25' },
];

interface AdbFastbootViewProps {
  initialSubMode?: ToolSubMode;
}

export function AdbFastbootView({ initialSubMode = 'fastboot' }: AdbFastbootViewProps) {
  const [subMode, setSubMode] = useState<ToolSubMode>(initialSubMode);

  useEffect(() => {
    setSubMode(initialSubMode);
  }, [initialSubMode]);

  // Shared console log for ADB & Fastboot workbench
  const [logs, setLogs] = useState<LogEntry[]>([
    {
      id: 'af-init',
      timestamp: nowTimestamp(),
      level: 'info',
      message: 'موتور WebUSB برای ADB و Fastboot آماده است.',
      detail: 'پشتیبانی کامل از تمام گوشی‌های اندرویدی (شیائومی، پیکسل، وان‌پلاس، موتورولا، اوپو/ریلمی، ویوو، ناتینگ، سونی، نوکیا، ایسوس، HTC، اینفینیکس/تکنو و سامسونگ) روی کابل OTG.',
    },
  ]);
  const logEndRef = useRef<HTMLDivElement | null>(null);

  // Fastboot state
  const fbSessionRef = useRef<FastbootWebUsbSession | null>(null);
  const fbAbortRef = useRef<AbortController | null>(null);
  const fbFileInputRef = useRef<HTMLInputElement | null>(null);
  const [fbConnected, setFbConnected] = useState(false);
  const [fbBusy, setFbBusy] = useState(false);
  const [fbInfo, setFbInfo] = useState<FastbootDeviceInfo | null>(null);
  const [fbError, setFbError] = useState<string | null>(null);
  const [fbPartition, setFbPartition] = useState('boot');
  const [fbFile, setFbFile] = useState<File | null>(null);
  const [fbProgress, setFbProgress] = useState<FastbootFlashProgress | null>(null);
  const [fbCommandInput, setFbCommandInput] = useState('getvar:all');

  // ADB state
  const adbSessionRef = useRef<AdbWebUsbSession | null>(null);
  const [adbConnected, setAdbConnected] = useState(false);
  const [adbBusy, setAdbBusy] = useState(false);
  const [adbSummary, setAdbSummary] = useState<AdbDeviceSummary | null>(null);
  const [adbError, setAdbError] = useState<string | null>(null);
  const [adbShellInput, setAdbShellInput] = useState('getprop ro.product.model');

  const appendLog = (level: LogLevel, message: string, detail?: string) => {
    setLogs((prev) => [
      ...prev.slice(-249),
      {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        timestamp: nowTimestamp(),
        level,
        message,
        detail,
      },
    ]);
  };

  useEffect(() => {
    logEndRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }, [logs.length]);

  // Clean up USB handles on unmount
  useEffect(() => {
    return () => {
      fbAbortRef.current?.abort();
      if (fbSessionRef.current) {
        fbSessionRef.current.disconnect(() => {});
      }
      if (adbSessionRef.current) {
        adbSessionRef.current.disconnect(() => {});
      }
    };
  }, []);

  // --- FASTBOOT HANDLERS ---
  const handleConnectFastboot = async (unfiltered = false) => {
    setFbError(null);
    setFbBusy(true);
    try {
      const dev = await requestFastbootUsbDevice(unfiltered);
      appendLog(
        'info',
        `دستگاه Fastboot انتخاب شد: ${dev.productName || 'Android Bootloader'}`,
        `VID: 0x${dev.vendorId.toString(16).toUpperCase()} · PID: 0x${dev.productId.toString(16).toUpperCase()}`
      );
      const session = new FastbootWebUsbSession(dev);
      await session.connect(appendLog);
      fbSessionRef.current = session;
      setFbConnected(true);
      const info = await session.getDeviceInfo(appendLog);
      setFbInfo(info);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'خطا در اتصال Fastboot.';
      setFbError(msg);
      setFbConnected(false);
      fbSessionRef.current = null;
      appendLog('error', msg);
    } finally {
      setFbBusy(false);
    }
  };

  const handleDisconnectFastboot = async () => {
    fbAbortRef.current?.abort();
    if (fbSessionRef.current) {
      await fbSessionRef.current.disconnect(appendLog);
      fbSessionRef.current = null;
    }
    setFbConnected(false);
    setFbInfo(null);
    setFbProgress(null);
  };

  const handleRunFastbootCommand = async (cmd: string) => {
    if (!fbSessionRef.current || !cmd.trim()) return;
    setFbError(null);
    setFbBusy(true);
    const trimmed = cmd.trim();
    appendLog('protocol', `fastboot > ${trimmed}`);
    try {
      const res = await fbSessionRef.current.sendCommand(trimmed, 20000);
      res.infoLines.forEach((line) => appendLog('info', line));
      if (res.status === 'OKAY') {
        appendLog('success', `OKAY ${res.message || '(انجام شد)'}`);
        if (trimmed.startsWith('reboot') || trimmed === 'continue') {
          setFbConnected(false);
          fbSessionRef.current = null;
        }
      } else {
        appendLog('error', `FAIL: ${res.message}`);
        setFbError(res.message);
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'خطا در اجرای فرمان Fastboot.';
      setFbError(msg);
      appendLog('error', msg);
    } finally {
      setFbBusy(false);
    }
  };

  const handleFastbootFlash = async () => {
    if (!fbSessionRef.current || !fbFile || !fbPartition.trim()) return;
    setFbError(null);
    setFbBusy(true);
    const controller = new AbortController();
    fbAbortRef.current = controller;
    try {
      await fbSessionRef.current.flashPartition(
        fbPartition.trim(),
        fbFile,
        appendLog,
        (p) => setFbProgress(p),
        controller.signal
      );
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'خطا در فلش Fastboot.';
      setFbError(msg);
      appendLog('error', msg);
    } finally {
      fbAbortRef.current = null;
      setFbBusy(false);
    }
  };

  // --- ADB HANDLERS ---
  const handleConnectAdb = async (unfiltered = false) => {
    setAdbError(null);
    setAdbBusy(true);
    try {
      const dev = await requestAdbUsbDevice(unfiltered);
      appendLog(
        'info',
        `دستگاه ADB انتخاب شد: ${dev.productName || 'Android Device'}`,
        `VID: 0x${dev.vendorId.toString(16).toUpperCase()} · PID: 0x${dev.productId.toString(16).toUpperCase()}`
      );
      const session = new AdbWebUsbSession(dev);
      const banner = await session.connectAndAuth(appendLog);
      adbSessionRef.current = session;
      setAdbConnected(true);
      const summary = await session.fetchDeviceSummary(banner);
      setAdbSummary(summary);
      appendLog('success', `مشخصات دستگاه خوانده شد: ${summary.model} (Android ${summary.androidVersion})`);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'خطا در اتصال ADB.';
      setAdbError(msg);
      setAdbConnected(false);
      adbSessionRef.current = null;
      appendLog('error', msg);
    } finally {
      setAdbBusy(false);
    }
  };

  const handleDisconnectAdb = async () => {
    if (adbSessionRef.current) {
      await adbSessionRef.current.disconnect(appendLog);
      adbSessionRef.current = null;
    }
    setAdbConnected(false);
    setAdbSummary(null);
  };

  const handleRunAdbShell = async (cmd: string) => {
    if (!adbSessionRef.current || !cmd.trim()) return;
    setAdbError(null);
    setAdbBusy(true);
    const trimmed = cmd.trim();
    appendLog('protocol', `adb shell $ ${trimmed}`);
    try {
      const output = await adbSessionRef.current.shell(trimmed);
      appendLog('info', output.trim() || '(خروجی خالی)');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'خطا در اجرای دستور ADB Shell.';
      setAdbError(msg);
      appendLog('error', msg);
    } finally {
      setAdbBusy(false);
    }
  };

  const handleAdbReboot = async (
    target: '' | 'bootloader' | 'download' | 'recovery' | 'sideload',
    labelFa: string
  ) => {
    if (!adbSessionRef.current) return;
    setAdbBusy(true);
    appendLog('protocol', `ارسال فرمان ریبوت ADB ← ${labelFa}...`);
    try {
      await adbSessionRef.current.reboot(target);
      appendLog('success', `فرمان انتقال به ${labelFa} ارسال شد.`);
      adbSessionRef.current = null;
      setAdbConnected(false);
      setAdbSummary(null);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'خطا در ارسال دستور ریبوت.';
      appendLog('error', msg);
    } finally {
      setAdbBusy(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Sub-mode Segmented Switcher */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-lg font-bold text-slate-900 dark:text-slate-100">
            ابزارهای WebUSB برای ADB و Fastboot
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            فلش مستقیم پارتیشن‌های <span className="font-mono" dir="ltr">.img</span> روی شیائومی، پیکسل، وان‌پلاس و اجرای دستورات ADB یا ریبوت مستقیم به Download Mode سامسونگ.
          </p>
        </div>

        <div className="inline-flex items-center p-1 rounded-xl bg-slate-200/80 dark:bg-slate-800 self-start">
          <button
            type="button"
            onClick={() => setSubMode('fastboot')}
            className={`min-h-[40px] px-4 py-1.5 text-xs sm:text-sm font-semibold rounded-lg transition-colors whitespace-nowrap ${
              subMode === 'fastboot'
                ? 'bg-white dark:bg-slate-900 text-blue-700 dark:text-blue-400 shadow-sm'
                : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100'
            }`}
          >
            Fastboot Flasher
          </button>
          <button
            type="button"
            onClick={() => setSubMode('adb')}
            className={`min-h-[40px] px-4 py-1.5 text-xs sm:text-sm font-semibold rounded-lg transition-colors whitespace-nowrap ${
              subMode === 'adb'
                ? 'bg-white dark:bg-slate-900 text-blue-700 dark:text-blue-400 shadow-sm'
                : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100'
            }`}
          >
            ADB Shell و ریبوت
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Left / Primary Operational Column */}
        <div className="lg:col-span-7 space-y-6">
          {subMode === 'fastboot' ? (
            <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden divide-y divide-slate-200 dark:divide-slate-800">
              {/* Fastboot Connection Bar */}
              <div className="p-5 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="flex items-center gap-2.5">
                    {fbConnected ? (
                      <CheckCircle2 className="w-5 h-5 text-emerald-600 dark:text-emerald-400 shrink-0" />
                    ) : (
                      <HardDriveDownload className="w-5 h-5 text-slate-500 dark:text-slate-400 shrink-0" />
                    )}
                    <div>
                      <h2 className="text-sm font-bold text-slate-900 dark:text-slate-100">
                        {fbConnected
                          ? `متصل به Fastboot — ${fbInfo?.product || 'Bootloader'}`
                          : 'اتصال به حالت Fastboot / Bootloader'}
                      </h2>
                      <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                        اینترفیس استاندارد <span className="font-mono" dir="ltr">0xFF / 0x42 / 0x03</span> — بدون نیاز به درایور جداگانه در اندروید OTG
                      </p>
                    </div>
                  </div>

                  {fbConnected ? (
                    <button
                      type="button"
                      onClick={handleDisconnectFastboot}
                      disabled={fbBusy}
                      className="min-h-[42px] px-3.5 py-2 text-xs font-semibold rounded-lg border border-slate-300 dark:border-slate-700 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 flex items-center gap-2 whitespace-nowrap"
                    >
                      <Unplug className="w-4 h-4" />
                      <span>قطع اتصال</span>
                    </button>
                  ) : (
                    <div className="flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => handleConnectFastboot(false)}
                        disabled={fbBusy}
                        className="min-h-[42px] px-4 py-2 text-xs font-semibold rounded-lg bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white flex items-center gap-2 whitespace-nowrap"
                      >
                        {fbBusy ? <Loader2 className="w-4 h-4 animate-spin" /> : <Cable className="w-4 h-4" />}
                        <span>اتصال Fastboot</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleConnectFastboot(true)}
                        disabled={fbBusy}
                        className="min-h-[42px] px-3.5 py-2 text-xs font-semibold rounded-lg border border-blue-200 dark:border-blue-800 bg-blue-50 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 hover:bg-blue-100 dark:hover:bg-blue-900/50 flex items-center gap-1.5 whitespace-nowrap"
                      >
                        <Radar className="w-4 h-4" />
                        <span>اسکن بدون فیلتر</span>
                      </button>
                    </div>
                  )}
                </div>

                {fbInfo && (
                  <dl className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-3 border-t border-slate-100 dark:border-slate-800 text-xs">
                    <div>
                      <dt className="text-slate-500 dark:text-slate-400">کد دستگاه</dt>
                      <dd className="font-mono font-semibold text-slate-900 dark:text-slate-100 mt-0.5" dir="ltr">
                        {fbInfo.product}
                      </dd>
                    </div>
                    <div>
                      <dt className="text-slate-500 dark:text-slate-400">وضعیت بوت‌لودر</dt>
                      <dd className="font-mono font-semibold text-slate-900 dark:text-slate-100 mt-0.5" dir="ltr">
                        {fbInfo.unlocked === 'yes' ? 'Unlocked' : fbInfo.unlocked}
                      </dd>
                    </div>
                    <div>
                      <dt className="text-slate-500 dark:text-slate-400">اسلات فعال</dt>
                      <dd className="font-mono font-semibold text-slate-900 dark:text-slate-100 mt-0.5" dir="ltr">
                        {fbInfo.currentSlot}
                      </dd>
                    </div>
                    <div>
                      <dt className="text-slate-500 dark:text-slate-400">حداکثر بافر</dt>
                      <dd className="font-mono tabular-nums text-slate-900 dark:text-slate-100 mt-0.5" dir="ltr">
                        {formatBytes(fbInfo.maxDownloadSize)}
                      </dd>
                    </div>
                  </dl>
                )}

                {fbError && (
                  <div className="p-3 rounded-lg border border-red-200 dark:border-red-900/60 bg-red-50 dark:bg-red-950/30 text-xs text-red-800 dark:text-red-200 flex items-start gap-2">
                    <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 text-red-600 dark:text-red-400" />
                    <span className="leading-relaxed">{fbError}</span>
                  </div>
                )}
              </div>

              {/* Fastboot Partition Flasher */}
              <div className="p-5 space-y-4">
                <div className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                  فلش فایل ایمیج روی پارتیشن (fastboot flash)
                </div>

                {/* Target Partition Picker */}
                <div className="space-y-2">
                  <label htmlFor="fb-part-input" className="block text-xs text-slate-600 dark:text-slate-400">
                    نام پارتیشن مقصد
                  </label>
                  <div className="flex flex-wrap gap-1.5">
                    {COMMON_FASTBOOT_PARTITIONS.map((p) => (
                      <button
                        key={p}
                        type="button"
                        onClick={() => setFbPartition(p)}
                        className={`min-h-[34px] px-2.5 py-1 text-xs font-mono rounded-lg border transition-colors ${
                          fbPartition === p
                            ? 'bg-slate-900 text-white border-slate-900 dark:bg-slate-100 dark:text-slate-900 dark:border-slate-100 font-semibold'
                            : 'bg-slate-50 dark:bg-slate-800/60 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800'
                        }`}
                        dir="ltr"
                      >
                        {p}
                      </button>
                    ))}
                  </div>
                  <input
                    id="fb-part-input"
                    type="text"
                    value={fbPartition}
                    onChange={(e) => setFbPartition(e.target.value)}
                    placeholder="مثلاً boot یا recovery یا vbmeta"
                    dir="ltr"
                    className="w-full min-h-[42px] px-3 py-2 text-xs font-mono rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-blue-600"
                  />
                </div>

                {/* Image File Picker */}
                <div className="flex flex-col sm:flex-row sm:items-center gap-3">
                  <input
                    ref={fbFileInputRef}
                    type="file"
                    accept=".img,.bin,.mbn,.elf"
                    className="hidden"
                    onChange={(e) => {
                      const picked = e.target.files?.[0];
                      if (picked) setFbFile(picked);
                      e.target.value = '';
                    }}
                  />
                  <button
                    type="button"
                    onClick={() => fbFileInputRef.current?.click()}
                    disabled={fbBusy}
                    className="min-h-[44px] px-4 py-2 text-xs font-semibold rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-800 dark:text-slate-100 hover:bg-slate-100 dark:hover:bg-slate-700 flex items-center justify-center gap-2 whitespace-nowrap"
                  >
                    <FolderOpen className="w-4 h-4" />
                    <span>انتخاب فایل .img / .bin</span>
                  </button>

                  <div className="flex-1 min-w-0 text-xs">
                    {fbFile ? (
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-mono text-slate-900 dark:text-slate-100 truncate" dir="ltr">
                          {fbFile.name}
                        </span>
                        <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400 shrink-0" dir="ltr">
                          {formatBytes(fbFile.size)}
                        </span>
                      </div>
                    ) : (
                      <span className="text-slate-500 dark:text-slate-400">
                        فایلی انتخاب نشده است (مانند boot.img یا recovery.img).
                      </span>
                    )}
                  </div>
                </div>

                {fbProgress && (
                  <div className="space-y-1.5">
                    <div className="flex items-center justify-between text-xs font-mono tabular-nums" dir="ltr">
                      <span>
                        {fbProgress.phase === 'downloading'
                          ? `Sending ${formatBytes(fbProgress.bytesSent)} / ${formatBytes(fbProgress.totalBytes)}`
                          : fbProgress.phase === 'flashing'
                          ? `Writing ${fbPartition}...`
                          : 'Done (OKAY)'}
                      </span>
                      <span>
                        {fbProgress.percent.toFixed(0)}% · {formatSpeed(fbProgress.speedBytesPerSec)}
                      </span>
                    </div>
                    <div className="h-2 w-full rounded-full bg-slate-200 dark:bg-slate-800 overflow-hidden">
                      <div
                        className="h-full bg-blue-700 dark:bg-blue-500 transition-transform duration-150 origin-right"
                        style={{
                          width: '100%',
                          transform: `scaleX(${Math.max(0.02, fbProgress.percent / 100)})`,
                        }}
                      />
                    </div>
                  </div>
                )}

                <div className="flex flex-wrap items-center gap-2.5">
                  {fbBusy && fbAbortRef.current ? (
                    <button
                      type="button"
                      onClick={() => fbAbortRef.current?.abort()}
                      className="min-h-[44px] px-5 py-2 text-xs font-semibold rounded-xl bg-red-600 hover:bg-red-700 text-white flex items-center gap-2"
                    >
                      <Square className="w-4 h-4 fill-current" />
                      <span>توقف</span>
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={handleFastbootFlash}
                      disabled={!fbConnected || !fbFile || !fbPartition.trim() || fbBusy}
                      className="min-h-[44px] px-5 py-2 text-xs font-semibold rounded-xl bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white disabled:bg-slate-300 dark:disabled:bg-slate-800 disabled:text-slate-500 flex items-center gap-2"
                    >
                      <Play className="w-4 h-4 fill-current" />
                      <span>فلش پارتیشن {fbPartition}</span>
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={() => handleRunFastbootCommand(`erase:${fbPartition.trim()}`)}
                    disabled={!fbConnected || !fbPartition.trim() || fbBusy}
                    className="min-h-[44px] px-3.5 py-2 text-xs font-medium rounded-xl border border-red-200 dark:border-red-900/60 text-red-700 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/30 disabled:opacity-40"
                  >
                    پاکسازی پارتیشن (erase)
                  </button>
                </div>
              </div>

              {/* Fastboot Quick Reboot & Custom Command */}
              <div className="p-5 space-y-4">
                <div className="flex flex-wrap gap-2">
                  {[
                    { label: 'ریبوت سیستم', cmd: 'reboot' },
                    { label: 'ریبوت بوت‌لودر', cmd: 'reboot-bootloader' },
                    { label: 'ریبوت ریکاوری', cmd: 'reboot-recovery' },
                    { label: 'ریبوت FastbootD', cmd: 'reboot-fastboot' },
                    { label: 'اسلات A', cmd: 'set_active:a' },
                    { label: 'اسلات B', cmd: 'set_active:b' },
                  ].map((item) => (
                    <button
                      key={item.cmd}
                      type="button"
                      disabled={!fbConnected || fbBusy}
                      onClick={() => handleRunFastbootCommand(item.cmd)}
                      className="min-h-[40px] px-3 py-1.5 text-xs font-medium rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 whitespace-nowrap"
                    >
                      {item.label}
                    </button>
                  ))}
                </div>

                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    handleRunFastbootCommand(fbCommandInput);
                  }}
                  className="flex items-center gap-2"
                >
                  <input
                    type="text"
                    value={fbCommandInput}
                    onChange={(e) => setFbCommandInput(e.target.value)}
                    placeholder="فرمان دلخواه Fastboot (مثلاً getvar:all یا oem device-info)"
                    dir="ltr"
                    className="flex-1 min-h-[42px] px-3 py-2 text-xs font-mono rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-blue-600"
                  />
                  <button
                    type="submit"
                    disabled={!fbConnected || fbBusy || !fbCommandInput.trim()}
                    className="min-h-[42px] px-4 py-2 text-xs font-semibold rounded-lg bg-slate-900 dark:bg-slate-100 text-white dark:text-slate-900 disabled:opacity-40 flex items-center gap-1.5 whitespace-nowrap"
                  >
                    <Send className="w-3.5 h-3.5" />
                    <span>اجرا</span>
                  </button>
                </form>
              </div>
            </section>
          ) : (
            <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden divide-y divide-slate-200 dark:divide-slate-800">
              {/* ADB Connection Bar */}
              <div className="p-5 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="flex items-center gap-2.5">
                    {adbConnected ? (
                      <CheckCircle2 className="w-5 h-5 text-emerald-600 dark:text-emerald-400 shrink-0" />
                    ) : (
                      <Terminal className="w-5 h-5 text-slate-500 dark:text-slate-400 shrink-0" />
                    )}
                    <div>
                      <h2 className="text-sm font-bold text-slate-900 dark:text-slate-100">
                        {adbConnected
                          ? `متصل به ADB — ${adbSummary?.model || 'Android'}`
                          : 'اتصال ADB (با احراز هویت RSA-2048)'}
                      </h2>
                      <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                        نیازمند روشن بودن <span className="font-mono" dir="ltr">USB Debugging</span> روی گوشی مقصد و تایید پنجره Allow
                      </p>
                    </div>
                  </div>

                  {adbConnected ? (
                    <button
                      type="button"
                      onClick={handleDisconnectAdb}
                      disabled={adbBusy}
                      className="min-h-[42px] px-3.5 py-2 text-xs font-semibold rounded-lg border border-slate-300 dark:border-slate-700 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 flex items-center gap-2 whitespace-nowrap"
                    >
                      <Unplug className="w-4 h-4" />
                      <span>قطع اتصال</span>
                    </button>
                  ) : (
                    <div className="flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => handleConnectAdb(false)}
                        disabled={adbBusy}
                        className="min-h-[42px] px-4 py-2 text-xs font-semibold rounded-lg bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white flex items-center gap-2 whitespace-nowrap"
                      >
                        {adbBusy ? <Loader2 className="w-4 h-4 animate-spin" /> : <Cable className="w-4 h-4" />}
                        <span>اتصال ADB</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleConnectAdb(true)}
                        disabled={adbBusy}
                        className="min-h-[42px] px-3.5 py-2 text-xs font-semibold rounded-lg border border-blue-200 dark:border-blue-800 bg-blue-50 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 hover:bg-blue-100 dark:hover:bg-blue-900/50 flex items-center gap-1.5 whitespace-nowrap"
                      >
                        <Radar className="w-4 h-4" />
                        <span>اسکن بدون فیلتر</span>
                      </button>
                    </div>
                  )}
                </div>

                {adbSummary && (
                  <dl className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-3 border-t border-slate-100 dark:border-slate-800 text-xs">
                    <div>
                      <dt className="text-slate-500 dark:text-slate-400">مدل گوشی</dt>
                      <dd className="font-mono font-semibold text-slate-900 dark:text-slate-100 mt-0.5" dir="ltr">
                        {adbSummary.model}
                      </dd>
                    </div>
                    <div>
                      <dt className="text-slate-500 dark:text-slate-400">کدنام</dt>
                      <dd className="font-mono text-slate-900 dark:text-slate-100 mt-0.5" dir="ltr">
                        {adbSummary.deviceCodename}
                      </dd>
                    </div>
                    <div>
                      <dt className="text-slate-500 dark:text-slate-400">اندروید / SDK</dt>
                      <dd className="font-mono tabular-nums text-slate-900 dark:text-slate-100 mt-0.5" dir="ltr">
                        {adbSummary.androidVersion} (API {adbSummary.sdkVersion})
                      </dd>
                    </div>
                    <div>
                      <dt className="text-slate-500 dark:text-slate-400">شارژ باتری</dt>
                      <dd className="font-mono tabular-nums text-slate-900 dark:text-slate-100 mt-0.5" dir="ltr">
                        {adbSummary.batteryLevel}
                      </dd>
                    </div>
                  </dl>
                )}

                {adbError && (
                  <div className="p-3 rounded-lg border border-red-200 dark:border-red-900/60 bg-red-50 dark:bg-red-950/30 text-xs text-red-800 dark:text-red-200 flex items-start gap-2">
                    <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 text-red-600 dark:text-red-400" />
                    <span className="leading-relaxed">{adbError}</span>
                  </div>
                )}
              </div>

              {/* One-Tap Reboot Modes (Including Direct Samsung Download Mode!) */}
              <div className="p-5 space-y-3">
                <div className="flex items-center gap-2 text-sm font-semibold text-slate-900 dark:text-slate-100">
                  <Power className="w-4 h-4 text-slate-500" />
                  <span>انتقال تک‌لمسی به حالت‌های فلش (بدون فشردن دکمه‌های گوشی)</span>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                  <button
                    type="button"
                    disabled={!adbConnected || adbBusy}
                    onClick={() => handleAdbReboot('download', 'Download Mode سامسونگ (Odin)')}
                    className="min-h-[44px] px-3.5 py-2 text-xs font-semibold rounded-xl border border-blue-200 dark:border-blue-800 bg-blue-50/70 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 hover:bg-blue-100 dark:hover:bg-blue-900/50 disabled:opacity-40 text-right"
                  >
                    ورود مستقیم به Download Mode (سامسونگ)
                  </button>
                  <button
                    type="button"
                    disabled={!adbConnected || adbBusy}
                    onClick={() => handleAdbReboot('bootloader', 'حالت Fastboot / Bootloader')}
                    className="min-h-[44px] px-3.5 py-2 text-xs font-semibold rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 text-right"
                  >
                    ورود به Fastboot / Bootloader
                  </button>
                  <button
                    type="button"
                    disabled={!adbConnected || adbBusy}
                    onClick={() => handleAdbReboot('recovery', 'حالت Recovery')}
                    className="min-h-[44px] px-3.5 py-2 text-xs font-medium rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 text-right"
                  >
                    ورود به ریکاوری (Recovery)
                  </button>
                  <button
                    type="button"
                    disabled={!adbConnected || adbBusy}
                    onClick={() => handleAdbReboot('sideload', 'حالت ADB Sideload')}
                    className="min-h-[44px] px-3.5 py-2 text-xs font-medium rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 text-right"
                  >
                    ورود به ADB Sideload
                  </button>
                </div>
              </div>

              {/* Interactive ADB Shell */}
              <div className="p-5 space-y-3">
                <div className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                  ترمینال دستورات ADB Shell
                </div>
                <div className="flex flex-wrap gap-1.5">
                  {QUICK_ADB_SHELL_COMMANDS.map((q) => (
                    <button
                      key={q.label}
                      type="button"
                      disabled={!adbConnected || adbBusy}
                      onClick={() => handleRunAdbShell(q.cmd)}
                      className="min-h-[36px] px-3 py-1 text-xs rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/70 text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
                    >
                      {q.label}
                    </button>
                  ))}
                </div>
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    handleRunAdbShell(adbShellInput);
                  }}
                  className="flex items-center gap-2"
                >
                  <input
                    type="text"
                    value={adbShellInput}
                    onChange={(e) => setAdbShellInput(e.target.value)}
                    placeholder="دستور shell (مثلاً getprop ro.build.version.security_patch)"
                    dir="ltr"
                    className="flex-1 min-h-[42px] px-3 py-2 text-xs font-mono rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-blue-600"
                  />
                  <button
                    type="submit"
                    disabled={!adbConnected || adbBusy || !adbShellInput.trim()}
                    className="min-h-[42px] px-4 py-2 text-xs font-semibold rounded-lg bg-slate-900 dark:bg-slate-100 text-white dark:text-slate-900 disabled:opacity-40 flex items-center gap-1.5 whitespace-nowrap"
                  >
                    <Send className="w-3.5 h-3.5" />
                    <span>اجرا</span>
                  </button>
                </form>
              </div>
            </section>
          )}
        </div>

        {/* Right Column: Live ADB/Fastboot Terminal Output */}
        <section className="lg:col-span-5 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden flex flex-col">
          <div className="px-5 py-3.5 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between gap-2 bg-slate-50/70 dark:bg-slate-900/60">
            <div className="flex items-center gap-2 text-xs font-semibold text-slate-700 dark:text-slate-300">
              <span>خروجی کنسول ADB / Fastboot</span>
              <span aria-hidden="true" className="text-slate-400">·</span>
              <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400">
                {logs.length} خط
              </span>
            </div>
            <button
              type="button"
              onClick={() => setLogs([])}
              disabled={logs.length === 0}
              title="پاک کردن کنسول"
              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-md text-slate-500 hover:text-red-600 dark:hover:text-red-400 hover:bg-slate-200/70 dark:hover:bg-slate-800 disabled:opacity-40"
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="h-[420px] lg:h-[540px] overflow-y-auto p-4 bg-slate-950 text-slate-200 font-mono text-xs space-y-2">
            {logs.length === 0 ? (
              <div className="text-slate-500 font-sans text-xs py-10 text-center">
                کنسول خالی است.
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
                      <pre className={`${colorClass} whitespace-pre-wrap break-all font-mono text-[11px] flex-1`}>
                        {entry.message}
                      </pre>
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
        </section>
      </div>
    </div>
  );
}
