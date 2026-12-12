import { AlertTriangle, ShieldAlert, X } from 'lucide-react';
import {
  DeviceConnectionState,
  OdinOptions,
  SlotFileState,
} from '../types/odin';
import { formatBytes } from '../utils/formatters';

interface FlashConfirmModalProps {
  open: boolean;
  connection: DeviceConnectionState;
  activeSlots: SlotFileState[];
  options: OdinOptions;
  onCancel: () => void;
  onConfirm: () => void;
}

export function FlashConfirmModal({
  open,
  connection,
  activeSlots,
  options,
  onCancel,
  onConfirm,
}: FlashConfirmModalProps) {
  if (!open) return null;

  const totalBytes = activeSlots.reduce(
    (sum, s) => sum + s.entries.reduce((acc, e) => acc + e.size, 0),
    0
  );
  const totalPartitions = activeSlots.reduce((sum, s) => sum + s.entries.length, 0);
  const isPractice = connection.mode === 'practice';

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="flash-confirm-title"
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-950/60 backdrop-blur-sm p-0 sm:p-4"
    >
      <div className="w-full sm:max-w-lg bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-t-3xl sm:rounded-2xl overflow-hidden shadow-2xl">
        {/* Mobile drag affordance */}
        <div className="sm:hidden pt-3 pb-1 flex justify-center">
          <div className="w-10 h-1.5 rounded-full bg-slate-300 dark:bg-slate-700" />
        </div>

        <div className="px-5 py-4 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <ShieldAlert className="w-5 h-5 text-amber-600 dark:text-amber-400 shrink-0" />
            <h2
              id="flash-confirm-title"
              className="text-base font-bold text-slate-900 dark:text-slate-100"
            >
              {isPractice ? 'تایید اجرای فلش آزمایشی' : 'تایید نهایی پیش از نوشتن روی گوشی'}
            </h2>
          </div>
          <button
            type="button"
            onClick={onCancel}
            aria-label="بستن"
            className="min-h-[40px] min-w-[40px] rounded-lg flex items-center justify-center text-slate-500 hover:text-slate-900 dark:hover:text-slate-100 hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 space-y-4 max-h-[70vh] overflow-y-auto">
          {!isPractice && (
            <div className="p-3.5 rounded-xl border border-amber-200 dark:border-amber-900/60 bg-amber-50 dark:bg-amber-950/30 text-xs text-amber-900 dark:text-amber-200 leading-relaxed flex items-start gap-2.5">
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 text-amber-600 dark:text-amber-400" />
              <span>
                در طول عملیات فلش به هیچ عنوان کابل USB-C / OTG را جدا نکنید و صفحه گوشی میزبان را قفل ننمایید. شارژ هر دو گوشی باید بالای ۵۰٪ باشد.
              </span>
            </div>
          )}

          <div>
            <div className="text-xs font-semibold text-slate-500 dark:text-slate-400 mb-2">
              دستگاه مقصد و اسلات‌های انتخاب‌شده
            </div>
            <div className="divide-y divide-slate-100 dark:divide-slate-800 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden text-xs">
              <div className="px-3.5 py-2.5 flex items-center justify-between bg-slate-50/70 dark:bg-slate-800/40">
                <span className="text-slate-500 dark:text-slate-400">دستگاه مقصد</span>
                <span className="font-mono font-semibold text-slate-900 dark:text-slate-100" dir="ltr">
                  {connection.usbDeviceName}
                </span>
              </div>
              {activeSlots.map((slot) => (
                <div key={slot.slot} className="px-3.5 py-2.5 flex items-center justify-between gap-3">
                  <span className="font-mono font-bold text-slate-900 dark:text-slate-100 shrink-0" dir="ltr">
                    {slot.slot}
                  </span>
                  <span className="font-mono text-slate-600 dark:text-slate-300 truncate" dir="ltr">
                    {slot.fileName}
                  </span>
                  <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400 shrink-0" dir="ltr">
                    {formatBytes(slot.fileSize)}
                  </span>
                </div>
              ))}
              <div className="px-3.5 py-2.5 flex items-center justify-between bg-slate-50/70 dark:bg-slate-800/40 font-semibold">
                <span className="text-slate-700 dark:text-slate-200">
                  مجموع ({totalPartitions} پارتیشن)
                </span>
                <span className="font-mono tabular-nums text-slate-900 dark:text-slate-100" dir="ltr">
                  {formatBytes(totalBytes)}
                </span>
              </div>
            </div>
          </div>

          <div className="text-xs text-slate-600 dark:text-slate-400 flex flex-wrap items-center gap-x-2 gap-y-1">
            <span>Auto Reboot: {options.autoReboot ? 'فعال' : 'غیرفعال'}</span>
            <span aria-hidden="true">·</span>
            <span>F. Reset Time: {options.fResetTime ? 'فعال' : 'غیرفعال'}</span>
            <span aria-hidden="true">·</span>
            <span>بسته انتقال: {options.chunkSizeKb} KB</span>
            {options.rePartition && (
              <>
                <span aria-hidden="true">·</span>
                <span className="text-red-600 dark:text-red-400 font-semibold">Re-Partition فعال</span>
              </>
            )}
            {options.nandErase && (
              <>
                <span aria-hidden="true">·</span>
                <span className="text-red-600 dark:text-red-400 font-semibold">NAND Erase فعال</span>
              </>
            )}
          </div>
        </div>

        <div className="px-5 py-4 border-t border-slate-200 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-900/70 flex items-center justify-end gap-2.5 pb-safe">
          <button
            type="button"
            onClick={onCancel}
            className="min-h-[44px] px-4 py-2 text-sm font-medium rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            انصراف
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className="min-h-[44px] px-5 py-2 text-sm font-semibold rounded-xl bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white transition-colors"
          >
            {isPractice ? 'شروع تست آزمایشی' : 'تایید و شروع فلش'}
          </button>
        </div>
      </div>
    </div>
  );
}
