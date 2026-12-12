import { Cable, Cpu, HardDriveDownload, Settings2, Terminal, Unplug, BookOpen } from 'lucide-react';
import { AppTab, ConnectionStatus, DeviceConnectionState } from '../types/odin';

interface TopBarProps {
  activeTab: AppTab;
  onSelectTab: (tab: AppTab) => void;
  connection: DeviceConnectionState;
  onConnectUsb: () => void;
  onDisconnect: () => void;
}

const NAV_ITEMS: Array<{ id: AppTab; label: string; mobileLabel: string; icon: typeof HardDriveDownload }> = [
  { id: AppTab.FLASHER, label: 'فلش ادین', mobileLabel: 'ادین', icon: HardDriveDownload },
  { id: AppTab.ADB_FASTBOOT, label: 'ADB و Fastboot', mobileLabel: 'ADB/FB', icon: Terminal },
  { id: AppTab.PIT, label: 'جدول PIT', mobileLabel: 'PIT', icon: Cpu },
  { id: AppTab.OPTIONS, label: 'تنظیمات', mobileLabel: 'تنظیمات', icon: Settings2 },
  { id: AppTab.GUIDE, label: 'راهنمای OTG', mobileLabel: 'راهنما', icon: BookOpen },
];

export function TopBar({
  activeTab,
  onSelectTab,
  connection,
  onConnectUsb,
  onDisconnect,
}: TopBarProps) {
  const isConnected = connection.mode !== 'disconnected';
  const isBusy =
    connection.status === ConnectionStatus.CONNECTING ||
    connection.status === ConnectionStatus.HANDSHAKING ||
    connection.status === ConnectionStatus.FLASHING;

  return (
    <>
      <header className="md:sticky md:top-0 z-30 bg-white/95 dark:bg-slate-950/95 backdrop-blur-md border-b border-slate-200 dark:border-slate-800">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-14 md:h-16 flex items-center justify-between gap-8">
          {/* Zone 1: Single-line Brand Wordmark */}
          <button
            type="button"
            onClick={() => onSelectTab(AppTab.FLASHER)}
            className="text-lg font-bold tracking-tight text-slate-900 dark:text-slate-100 whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600 rounded"
          >
            فلش‌ادین
          </button>

          {/* Zone 2: Clean single-line text navigation links (Desktop) */}
          <nav
            aria-label="ناوبری اصلی"
            className="hidden md:flex items-center gap-7 text-sm font-medium"
          >
            {NAV_ITEMS.map((item) => {
              const isActive = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => onSelectTab(item.id)}
                  className={`relative py-1 whitespace-nowrap shrink-0 transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600 rounded ${
                    isActive
                      ? 'text-blue-700 dark:text-blue-400 font-semibold'
                      : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100'
                  }`}
                >
                  {item.label}
                  {isActive && (
                    <span
                      aria-hidden="true"
                      className="absolute inset-x-0 -bottom-[21px] h-0.5 bg-blue-700 dark:bg-blue-400"
                    />
                  )}
                </button>
              );
            })}
          </nav>

          {/* Zone 3: Single Primary Action */}
          <div className="flex items-center shrink-0">
            {isConnected ? (
              <button
                type="button"
                onClick={onDisconnect}
                disabled={connection.status === ConnectionStatus.FLASHING}
                className="min-h-[40px] sm:min-h-[42px] px-4 py-2 text-xs sm:text-sm font-semibold rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed transition-colors flex items-center gap-2 whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600"
              >
                <Unplug className="w-4 h-4 shrink-0" />
                <span>قطع اتصال</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={onConnectUsb}
                disabled={isBusy}
                className="min-h-[40px] sm:min-h-[42px] px-4 py-2 text-xs sm:text-sm font-semibold rounded-lg bg-blue-700 hover:bg-blue-800 dark:bg-blue-600 dark:hover:bg-blue-500 text-white disabled:opacity-60 disabled:cursor-not-allowed transition-colors flex items-center gap-2 whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600 focus-visible:ring-offset-2 dark:focus-visible:ring-offset-slate-950"
              >
                <Cable className="w-4 h-4 shrink-0" />
                <span>{isBusy ? 'در حال اتصال...' : 'اتصال USB'}</span>
              </button>
            )}
          </div>
        </div>
      </header>

      {/* Mobile Bottom Tab Navigation (Natural Thumb Zone, < 10% viewport height) */}
      <nav
        aria-label="ناوبری موبایل"
        className="md:hidden fixed bottom-0 inset-x-0 z-40 bg-white/95 dark:bg-slate-950/95 backdrop-blur-md border-t border-slate-200 dark:border-slate-800 pb-safe"
      >
        <div className="grid grid-cols-5 h-14">
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectTab(item.id)}
                className={`min-h-[44px] flex flex-col items-center justify-center gap-0.5 transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-blue-600 ${
                  isActive
                    ? 'text-blue-700 dark:text-blue-400 font-semibold'
                    : 'text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
                }`}
              >
                <Icon className="w-5 h-5" />
                <span className="text-[10px] leading-none whitespace-nowrap">{item.mobileLabel}</span>
              </button>
            );
          })}
        </div>
      </nav>
    </>
  );
}
