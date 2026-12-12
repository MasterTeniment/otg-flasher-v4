import { useMemo, useRef, useState } from 'react';
import {
  Cpu,
  Download,
  FolderOpen,
  Loader2,
  Search,
  AlertCircle,
} from 'lucide-react';
import { ConnectionStatus, DeviceConnectionState, PitData } from '../types/odin';
import { getDeviceTypeLabel } from '../protocol/pitParser';

interface PitInspectorViewProps {
  pit: PitData | null;
  connection: DeviceConnectionState;
  isReadingPit: boolean;
  pitError: string | null;
  onReadPitFromDevice: () => void;
  onLoadLocalPitFile: (file: File) => void;
}

export function PitInspectorView({
  pit,
  connection,
  isReadingPit,
  pitError,
  onReadPitFromDevice,
  onLoadLocalPitFile,
}: PitInspectorViewProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [binaryFilter, setBinaryFilter] = useState<'all' | 'ap' | 'cp'>('all');
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const filteredEntries = useMemo(() => {
    if (!pit) return [];
    const q = searchQuery.trim().toLowerCase();
    return pit.entries.filter((entry) => {
      if (binaryFilter === 'ap' && entry.binaryType !== 0) return false;
      if (binaryFilter === 'cp' && entry.binaryType !== 1) return false;
      if (!q) return true;
      return (
        entry.partitionName.toLowerCase().includes(q) ||
        entry.flashFilename.toLowerCase().includes(q) ||
        String(entry.partitionId).includes(q)
      );
    });
  }, [pit, searchQuery, binaryFilter]);

  const handleExportCsv = () => {
    if (!pit) return;
    const header = 'ID,PartitionName,FlashFilename,BinaryType,Storage,BlockOffset,BlockCount\n';
    const rows = pit.entries
      .map(
        (e) =>
          `${e.partitionId},"${e.partitionName}","${e.flashFilename}",${e.binaryType === 0 ? 'AP' : 'CP'},${getDeviceTypeLabel(e.deviceType)},${e.blockSizeOrOffset},${e.blockCount}`
      )
      .join('\n');
    const blob = new Blob([header + rows], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `pit-table-${pit.cpuBlId || 'samsung'}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const isConnected = connection.mode !== 'disconnected';
  const isFlashing = connection.status === ConnectionStatus.FLASHING;

  return (
    <div className="space-y-6">
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h1 className="text-lg font-bold text-slate-900 dark:text-slate-100">
              تحلیلگر جدول پارتیشن (PIT Inspector)
            </h1>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
              جدول PIT را مستقیماً از گوشی متصل بخوانید یا یک فایل باینری <span className="font-mono" dir="ltr">.pit</span> را از حافظه بارگذاری کنید.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <input
              ref={fileInputRef}
              type="file"
              accept=".pit"
              className="hidden"
              onChange={(e) => {
                const picked = e.target.files?.[0];
                if (picked) onLoadLocalPitFile(picked);
                e.target.value = '';
              }}
            />
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              disabled={isFlashing}
              className="min-h-[44px] px-4 py-2 text-xs sm:text-sm font-medium rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50 transition-colors flex items-center gap-2 whitespace-nowrap"
            >
              <FolderOpen className="w-4 h-4 shrink-0" />
              <span>باز کردن فایل .pit</span>
            </button>

            <button
              type="button"
              onClick={onReadPitFromDevice}
              disabled={!isConnected || isReadingPit || isFlashing}
              className="min-h-[44px] px-4 py-2 text-xs sm:text-sm font-semibold rounded-xl bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white disabled:bg-slate-300 dark:disabled:bg-slate-800 disabled:text-slate-500 transition-colors flex items-center gap-2 whitespace-nowrap"
            >
              {isReadingPit ? (
                <Loader2 className="w-4 h-4 animate-spin shrink-0" />
              ) : (
                <Cpu className="w-4 h-4 shrink-0" />
              )}
              <span>خواندن PIT از گوشی متصل</span>
            </button>
          </div>
        </div>

        {pitError && (
          <div className="mx-5 mt-4 p-3.5 rounded-xl border border-red-200 dark:border-red-900/60 bg-red-50 dark:bg-red-950/30 text-xs text-red-800 dark:text-red-200 flex items-start gap-2.5">
            <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-red-600 dark:text-red-400" />
            <span>{pitError}</span>
          </div>
        )}

        {pit ? (
          <>
            {/* Unboxed PIT Metadata Summary + Filter Bar */}
            <div className="px-5 py-4 border-b border-slate-200 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-900/60 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
              <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs text-slate-600 dark:text-slate-400">
                <span className="font-semibold text-slate-900 dark:text-slate-100">
                  {pit.sourceLabel}
                </span>
                <span aria-hidden="true">·</span>
                <span className="font-mono tabular-nums" dir="ltr">
                  Magic: 0x{pit.magic.toString(16).toUpperCase()}
                </span>
                <span aria-hidden="true">·</span>
                <span className="font-mono" dir="ltr">
                  {pit.cpuBlId}
                </span>
                <span aria-hidden="true">·</span>
                <span className="tabular-nums">{pit.entryCount} پارتیشن</span>
              </div>

              <div className="flex flex-wrap items-center gap-2.5">
                <div className="relative flex-1 sm:flex-initial sm:w-56">
                  <Search className="w-4 h-4 text-slate-400 absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="جستجوی پارتیشن یا فایل..."
                    className="w-full min-h-[40px] pr-9 pl-3 py-1.5 text-xs rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 text-slate-900 dark:text-slate-100 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-blue-600"
                  />
                </div>

                {/* Interactive Segmented Filter */}
                <div className="flex items-center p-1 rounded-lg bg-slate-200/70 dark:bg-slate-800 text-xs">
                  {(
                    [
                      { id: 'all', label: 'همه' },
                      { id: 'ap', label: 'AP' },
                      { id: 'cp', label: 'CP' },
                    ] as const
                  ).map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setBinaryFilter(item.id)}
                      className={`min-h-[32px] px-3 py-1 rounded-md font-medium transition-colors whitespace-nowrap ${
                        binaryFilter === item.id
                          ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-slate-100 shadow-sm'
                          : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100'
                      }`}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>

                <button
                  type="button"
                  onClick={handleExportCsv}
                  className="min-h-[40px] px-3 py-1.5 text-xs font-medium rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 flex items-center gap-1.5 whitespace-nowrap"
                >
                  <Download className="w-3.5 h-3.5" />
                  <span>خروجی CSV</span>
                </button>
              </div>
            </div>

            {/* High-Density Technical Partition Table */}
            <div className="overflow-x-auto">
              <table className="w-full text-xs">
                <thead>
                  <tr className="border-b border-slate-200 dark:border-slate-800 text-slate-500 dark:text-slate-400 bg-slate-50/40 dark:bg-slate-900/40">
                    <th className="px-4 py-3 text-right font-semibold">شناسه (ID)</th>
                    <th className="px-4 py-3 text-right font-semibold">نام پارتیشن</th>
                    <th className="px-4 py-3 text-right font-semibold">نام فایل فلش</th>
                    <th className="px-4 py-3 text-right font-semibold">بخش</th>
                    <th className="px-4 py-3 text-right font-semibold">نوع حافظه</th>
                    <th className="px-4 py-3 text-left font-semibold">تعداد بلاک</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {filteredEntries.map((entry) => (
                    <tr
                      key={`${entry.partitionId}-${entry.partitionName}`}
                      className="hover:bg-slate-50 dark:hover:bg-slate-800/40 transition-colors"
                    >
                      <td className="px-4 py-2.5 font-mono tabular-nums text-slate-500 dark:text-slate-400" dir="ltr">
                        #{entry.partitionId}
                      </td>
                      <td className="px-4 py-2.5 font-mono font-semibold text-slate-900 dark:text-slate-100" dir="ltr">
                        {entry.partitionName || '—'}
                      </td>
                      <td className="px-4 py-2.5 font-mono text-slate-700 dark:text-slate-300" dir="ltr">
                        {entry.flashFilename || '—'}
                      </td>
                      <td className="px-4 py-2.5 font-mono text-slate-600 dark:text-slate-400" dir="ltr">
                        {entry.binaryType === 0 ? 'AP' : 'CP'}
                      </td>
                      <td className="px-4 py-2.5 font-mono text-slate-600 dark:text-slate-400" dir="ltr">
                        {getDeviceTypeLabel(entry.deviceType)}
                      </td>
                      <td className="px-4 py-2.5 font-mono tabular-nums text-left text-slate-700 dark:text-slate-300" dir="ltr">
                        {entry.blockCount.toLocaleString('en-US')}
                      </td>
                    </tr>
                  ))}
                  {filteredEntries.length === 0 && (
                    <tr>
                      <td colSpan={6} className="px-4 py-8 text-center text-slate-500 dark:text-slate-400">
                        هیچ پارتیشنی با عبارت «{searchQuery}» یافت نشد.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </>
        ) : (
          <div className="p-10 text-center space-y-3">
            <Cpu className="w-8 h-8 mx-auto text-slate-400 dark:text-slate-500" />
            <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
              هنوز جدول PIT بارگذاری نشده است
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 max-w-md mx-auto leading-relaxed">
              پس از اتصال گوشی سامسونگ در حالت Download Mode (یا فعال‌سازی حالت آزمایشی)، دکمه «خواندن PIT از گوشی متصل» را بزنید تا نقشه دقیق پارتیشن‌های حافظه نمایش داده شود و تطبیق خودکار فایل‌های فریمور فعال گردد.
            </p>
          </div>
        )}
      </section>
    </div>
  );
}
