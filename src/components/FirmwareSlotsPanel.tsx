import { useRef, useState } from 'react';
import {
  AlertTriangle,
  Check,
  ChevronDown,
  ChevronUp,
  FileArchive,
  FlaskConical,
  FolderOpen,
  Play,
  RotateCcw,
  Square,
  Trash2,
} from 'lucide-react';
import {
  ConnectionStatus,
  DeviceConnectionState,
  FIRMWARE_SLOTS,
  FirmwareSlotKey,
  FlashProgressState,
  SlotFileState,
} from '../types/odin';
import { formatBytes, formatDuration, formatSpeed } from '../utils/formatters';

interface FirmwareSlotsPanelProps {
  slots: Record<FirmwareSlotKey, SlotFileState>;
  connection: DeviceConnectionState;
  progress: FlashProgressState;
  onSelectFile: (slot: FirmwareSlotKey, file: File) => void;
  onToggleSlot: (slot: FirmwareSlotKey) => void;
  onClearSlot: (slot: FirmwareSlotKey) => void;
  onResetAll: () => void;
  onRequestStartFlash: () => void;
  onAbortFlash: () => void;
  onLoadPracticeFirmware: () => void;
}

export function FirmwareSlotsPanel({
  slots,
  connection,
  progress,
  onSelectFile,
  onToggleSlot,
  onClearSlot,
  onResetAll,
  onRequestStartFlash,
  onAbortFlash,
  onLoadPracticeFirmware,
}: FirmwareSlotsPanelProps) {
  const [expandedSlot, setExpandedSlot] = useState<FirmwareSlotKey | null>(null);
  const [dragOverSlot, setDragOverSlot] = useState<FirmwareSlotKey | null>(null);
  const inputRefs = useRef<Partial<Record<FirmwareSlotKey, HTMLInputElement | null>>>({});

  const slotList = FIRMWARE_SLOTS.map((meta) => ({
    meta,
    state: slots[meta.key],
  }));

  const enabledReadySlots = slotList.filter(
    ({ state }) => state.enabled && state.file && state.parseStatus === 'ready'
  );
  const totalSelectedBytes = enabledReadySlots.reduce(
    (sum, { state }) => sum + state.entries.reduce((s, e) => s + e.size, 0),
    0
  );
  const totalPartitionCount = enabledReadySlots.reduce(
    (sum, { state }) => sum + state.entries.length,
    0
  );

  const isFlashing = connection.status === ConnectionStatus.FLASHING;
  const isOdinReady =
    connection.mode !== 'disconnected' && connection.activeProtocol === 'odin';
  const canStartFlash =
    isOdinReady &&
    !isFlashing &&
    connection.status !== ConnectionStatus.CONNECTING &&
    connection.status !== ConnectionStatus.HANDSHAKING &&
    enabledReadySlots.length > 0;

  const cscState = slots[FirmwareSlotKey.CSC];
  const showCscWipeNotice =
    cscState.enabled && cscState.file !== null && !cscState.isHomeCsc;

  const handleDrop = (slotKey: FirmwareSlotKey, e: React.DragEvent) => {
    e.preventDefault();
    setDragOverSlot(null);
    if (isFlashing) return;
    const droppedFile = e.dataTransfer.files?.[0];
    if (droppedFile) {
      onSelectFile(slotKey, droppedFile);
    }
  };

  return (
    <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden flex flex-col">
      {/* Section Header */}
      <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-lg font-bold text-slate-900 dark:text-slate-100">
            اسلات‌های فریمور Odin
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            فایل‌های <span className="font-mono" dir="ltr">.tar</span> و <span className="font-mono" dir="ltr">.tar.md5</span> را مستقیم از حافظه گوشی انتخاب کنید (بدون آپلود به سرور).
          </p>
        </div>

        {connection.mode === 'practice' && (
          <button
            type="button"
            onClick={onLoadPracticeFirmware}
            disabled={isFlashing}
            className="min-h-[40px] px-3.5 py-2 text-xs font-semibold rounded-lg border border-blue-200 dark:border-blue-800 bg-blue-50 dark:bg-blue-950/40 text-blue-800 dark:text-blue-200 hover:bg-blue-100 dark:hover:bg-blue-900/50 disabled:opacity-50 transition-colors flex items-center gap-2 whitespace-nowrap"
          >
            <FlaskConical className="w-4 h-4 shrink-0" />
            <span>بارگذاری بسته نمونه آزمایشی</span>
          </button>
        )}
      </div>

      {/* 5 Classic Odin Slots */}
      <div className="divide-y divide-slate-100 dark:divide-slate-800">
        {slotList.map(({ meta, state }) => {
          const isExpanded = expandedSlot === meta.key;
          const isDragOver = dragOverSlot === meta.key;
          const hasFile = state.file !== null;

          return (
            <div
              key={meta.key}
              onDragOver={(e) => {
                e.preventDefault();
                if (!isFlashing) setDragOverSlot(meta.key);
              }}
              onDragLeave={() => setDragOverSlot(null)}
              onDrop={(e) => handleDrop(meta.key, e)}
              className={`p-4 sm:px-5 transition-colors ${
                isDragOver
                  ? 'bg-blue-50/70 dark:bg-blue-950/30'
                  : 'hover:bg-slate-50/60 dark:hover:bg-slate-800/30'
              }`}
            >
              <div className="flex items-start sm:items-center gap-3">
                {/* Enable Checkbox */}
                <button
                  type="button"
                  role="checkbox"
                  aria-checked={state.enabled}
                  aria-label={`فعال‌سازی اسلات ${meta.key}`}
                  disabled={!hasFile || isFlashing}
                  onClick={() => onToggleSlot(meta.key)}
                  className={`mt-1 sm:mt-0 min-h-[44px] min-w-[44px] -m-2 flex items-center justify-center shrink-0 disabled:opacity-40 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600 rounded-lg`}
                >
                  <span
                    className={`w-5 h-5 rounded border flex items-center justify-center transition-colors ${
                      state.enabled && hasFile
                        ? 'bg-blue-700 border-blue-700 dark:bg-blue-600 dark:border-blue-600 text-white'
                        : 'border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-900'
                    }`}
                  >
                    {state.enabled && hasFile && <Check className="w-3.5 h-3.5 stroke-[2.5]" />}
                  </span>
                </button>

                {/* Slot Button (Authentic Odin BL/AP/CP/CSC/USERDATA trigger) */}
                <input
                  ref={(el) => {
                    inputRefs.current[meta.key] = el;
                  }}
                  type="file"
                  accept=".tar,.md5,.img,.bin,.lz4,.mbn,.elf"
                  className="hidden"
                  onChange={(e) => {
                    const picked = e.target.files?.[0];
                    if (picked) {
                      onSelectFile(meta.key, picked);
                    }
                    e.target.value = '';
                  }}
                />
                <button
                  type="button"
                  disabled={isFlashing}
                  onClick={() => inputRefs.current[meta.key]?.click()}
                  className={`min-h-[44px] w-24 sm:w-28 px-3 py-2 rounded-lg font-mono text-xs sm:text-sm font-bold tracking-wide shrink-0 border transition-colors flex items-center justify-center gap-1.5 whitespace-nowrap focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600 ${
                    hasFile && state.parseStatus === 'ready'
                      ? 'bg-slate-900 text-white border-slate-900 dark:bg-slate-100 dark:text-slate-950 dark:border-slate-100 hover:bg-slate-800 dark:hover:bg-white'
                      : 'bg-slate-100 text-slate-800 border-slate-300 dark:bg-slate-800 dark:text-slate-100 dark:border-slate-700 hover:bg-slate-200 dark:hover:bg-slate-700'
                  } disabled:opacity-50`}
                >
                  <FolderOpen className="w-3.5 h-3.5 shrink-0 opacity-75" />
                  <span dir="ltr">{meta.key}</span>
                </button>

                {/* File Name & Unboxed Technical Metadata */}
                <div className="flex-1 min-w-0">
                  {hasFile ? (
                    <>
                      <div className="flex items-center gap-2 min-w-0">
                        <span
                          className="text-sm font-medium text-slate-900 dark:text-slate-100 truncate font-mono"
                          dir="ltr"
                          title={state.fileName}
                        >
                          {state.fileName}
                        </span>
                      </div>
                      <div className="mt-1 flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-slate-500 dark:text-slate-400">
                        <span className="font-mono tabular-nums" dir="ltr">
                          {formatBytes(state.fileSize)}
                        </span>
                        <span aria-hidden="true">·</span>
                        <span className="tabular-nums">
                          {state.parseStatus === 'parsing'
                            ? 'در حال تحلیل هدر TAR...'
                            : state.parseStatus === 'error'
                            ? 'خطا در ساختار فایل'
                            : `${state.entries.length} پارتیشن`}
                        </span>
                        {state.isMd5Package && (
                          <>
                            <span aria-hidden="true">·</span>
                            <span
                              className={
                                state.md5DeclaredHash
                                  ? 'text-emerald-700 dark:text-emerald-400 font-medium'
                                  : 'text-amber-700 dark:text-amber-400'
                              }
                            >
                              {state.md5DeclaredHash ? 'امضای MD5 معتبر' : 'بدون فوتر MD5'}
                            </span>
                          </>
                        )}
                        {meta.key === FirmwareSlotKey.CSC && (
                          <>
                            <span aria-hidden="true">·</span>
                            <span
                              className={
                                state.isHomeCsc
                                  ? 'text-emerald-700 dark:text-emerald-400 font-medium'
                                  : 'text-amber-700 dark:text-amber-400 font-medium'
                              }
                            >
                              {state.isHomeCsc ? 'حفظ اطلاعات (HOME_CSC)' : 'پاکسازی کامل (CSC)'}
                            </span>
                          </>
                        )}
                      </div>
                    </>
                  ) : (
                    <div>
                      <div className="text-sm font-medium text-slate-800 dark:text-slate-200">
                        {meta.titleFa}
                      </div>
                      <div className="text-xs text-slate-500 dark:text-slate-400 mt-0.5 line-clamp-1">
                        {meta.subtitleFa}
                      </div>
                    </div>
                  )}

                  {state.parseError && (
                    <p className="mt-1.5 text-xs text-red-600 dark:text-red-400">
                      {state.parseError}
                    </p>
                  )}
                </div>

                {/* Slot Row Actions */}
                {hasFile && (
                  <div className="flex items-center gap-1 shrink-0">
                    {state.entries.length > 0 && (
                      <button
                        type="button"
                        onClick={() => setExpandedSlot(isExpanded ? null : meta.key)}
                        aria-label="مشاهده پارتیشن‌های داخل فایل"
                        className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
                      >
                        {isExpanded ? (
                          <ChevronUp className="w-4 h-4" />
                        ) : (
                          <ChevronDown className="w-4 h-4" />
                        )}
                      </button>
                    )}
                    <button
                      type="button"
                      disabled={isFlashing}
                      onClick={() => {
                        if (isExpanded) setExpandedSlot(null);
                        onClearSlot(meta.key);
                      }}
                      aria-label={`حذف فایل ${meta.key}`}
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-slate-400 hover:text-red-600 dark:hover:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/30 disabled:opacity-40 transition-colors"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                )}
              </div>

              {/* Expandable Parsed TAR Partition Breakdown */}
              {isExpanded && state.entries.length > 0 && (
                <div className="mt-3 pt-3 border-t border-slate-100 dark:border-slate-800 pr-2 sm:pr-10">
                  <div className="text-xs font-semibold text-slate-700 dark:text-slate-300 mb-2 flex items-center gap-2">
                    <FileArchive className="w-3.5 h-3.5 text-slate-400" />
                    <span>محتویات استخراج‌شده از هدر فایل ({state.entries.length} مورد)</span>
                  </div>
                  <div className="overflow-x-auto">
                    <table className="w-full text-xs">
                      <thead>
                        <tr className="text-slate-500 dark:text-slate-400 border-b border-slate-100 dark:border-slate-800">
                          <th className="py-1.5 text-right font-medium">نام ایمیج</th>
                          <th className="py-1.5 text-right font-medium">پارتیشن PIT</th>
                          <th className="py-1.5 text-left font-medium">حجم</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100 dark:divide-slate-800/70">
                        {state.entries.map((entry, idx) => (
                          <tr key={`${entry.name}-${idx}`}>
                            <td className="py-1.5 font-mono text-slate-800 dark:text-slate-200" dir="ltr">
                              {entry.name}
                            </td>
                            <td className="py-1.5 font-mono text-slate-600 dark:text-slate-400" dir="ltr">
                              {entry.matchedPartitionName
                                ? `${entry.matchedPartitionName} (#${entry.matchedPitId})`
                                : 'تطبیق خودکار حین فلش'}
                            </td>
                            <td
                              className="py-1.5 font-mono tabular-nums text-left text-slate-600 dark:text-slate-400"
                              dir="ltr"
                            >
                              {formatBytes(entry.size)}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}
            </div>
          );
        })}
      </div>

      {/* CSC Data Wipe Warning */}
      {showCscWipeNotice && (
        <div className="mx-5 mt-4 p-3.5 rounded-xl border border-amber-200 dark:border-amber-900/60 bg-amber-50 dark:bg-amber-950/30 text-xs text-amber-900 dark:text-amber-200 flex items-start gap-2.5">
          <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 text-amber-600 dark:text-amber-400" />
          <div className="leading-relaxed">
            <strong className="font-semibold">هشدار پاکسازی اطلاعات:</strong> فایل انتخاب‌شده در اسلات CSC از نوع <span className="font-mono" dir="ltr">HOME_CSC</span> نیست و پس از فلش، تمام اطلاعات کاربر روی گوشی مقصد ریست فکتوری خواهد شد.
          </div>
        </div>
      )}

      {/* Live Transfer Progress Panel */}
      {(progress.active || progress.percent > 0) && (
        <div className="mx-5 mt-4 pt-4 border-t border-slate-200 dark:border-slate-800 space-y-2.5">
          <div className="flex items-center justify-between gap-2 text-xs">
            <div className="font-semibold text-slate-900 dark:text-slate-100 truncate">
              {progress.phaseLabel}
              {progress.currentFileName && (
                <span className="font-mono font-normal text-slate-500 dark:text-slate-400 mr-2" dir="ltr">
                  ({progress.currentFileName})
                </span>
              )}
            </div>
            <span className="font-mono font-bold text-blue-700 dark:text-blue-400 tabular-nums shrink-0" dir="ltr">
              {progress.percent.toFixed(1)}%
            </span>
          </div>

          <div
            role="progressbar"
            aria-valuenow={Math.round(progress.percent)}
            aria-valuemin={0}
            aria-valuemax={100}
            className="h-2.5 w-full rounded-full bg-slate-200 dark:bg-slate-800 overflow-hidden"
          >
            <div
              className={`h-full transition-transform duration-150 origin-right ${
                connection.status === ConnectionStatus.FAIL
                  ? 'bg-red-600'
                  : connection.status === ConnectionStatus.PASS
                  ? 'bg-emerald-600'
                  : 'bg-blue-700 dark:bg-blue-500'
              }`}
              style={{
                width: '100%',
                transform: `scaleX(${Math.max(0.01, Math.min(1, progress.percent / 100))})`,
              }}
            />
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500 dark:text-slate-400 font-mono tabular-nums" dir="ltr">
            <span>
              {formatBytes(progress.bytesSent)} / {formatBytes(progress.totalBytes)}
            </span>
            <span>
              {progress.currentFileIndex}/{progress.totalFiles} files · {formatSpeed(progress.speedBytesPerSec)} · {formatDuration(progress.elapsedMs)}
            </span>
          </div>
        </div>
      )}

      {/* Primary Action Footer */}
      <div className="p-5 mt-4 border-t border-slate-200 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-900/60 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="text-xs text-slate-600 dark:text-slate-400 flex flex-wrap items-center gap-x-2 gap-y-1">
          <span className="font-semibold text-slate-900 dark:text-slate-100 tabular-nums">
            {enabledReadySlots.length} اسلات فعال
          </span>
          <span aria-hidden="true">·</span>
          <span className="tabular-nums">{totalPartitionCount} پارتیشن</span>
          <span aria-hidden="true">·</span>
          <span className="font-mono tabular-nums" dir="ltr">
            {formatBytes(totalSelectedBytes)}
          </span>
        </div>

        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={onResetAll}
            disabled={isFlashing}
            className="min-h-[46px] px-4 py-2 text-sm font-medium rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 transition-colors flex items-center justify-center gap-2 whitespace-nowrap"
          >
            <RotateCcw className="w-4 h-4 shrink-0" />
            <span>بازنشانی</span>
          </button>

          {isFlashing ? (
            <button
              type="button"
              onClick={onAbortFlash}
              className="min-h-[46px] flex-1 sm:flex-initial px-6 py-2 text-sm font-semibold rounded-xl bg-red-600 hover:bg-red-700 text-white transition-colors flex items-center justify-center gap-2 whitespace-nowrap"
            >
              <Square className="w-4 h-4 shrink-0 fill-current" />
              <span>توقف اضطراری</span>
            </button>
          ) : (
            <button
              type="button"
              disabled={!canStartFlash}
              onClick={onRequestStartFlash}
              className="min-h-[46px] flex-1 sm:flex-initial px-6 py-2 text-sm font-semibold rounded-xl bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white disabled:bg-slate-300 dark:disabled:bg-slate-800 disabled:text-slate-500 dark:disabled:text-slate-500 disabled:cursor-not-allowed transition-colors flex items-center justify-center gap-2 whitespace-nowrap"
            >
              <Play className="w-4 h-4 shrink-0 fill-current" />
              <span>شروع فلش</span>
            </button>
          )}
        </div>
      </div>
    </section>
  );
}
