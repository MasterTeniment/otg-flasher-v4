import { useCallback, useEffect, useRef, useState } from 'react';
import { TopBar } from './components/TopBar';
import { DeviceStatusPanel } from './components/DeviceStatusPanel';
import { FirmwareSlotsPanel } from './components/FirmwareSlotsPanel';
import { PitInspectorView } from './components/PitInspectorView';
import { OdinOptionsView } from './components/OdinOptionsView';
import { OtgGuideView } from './components/OtgGuideView';
import { FlashConfirmModal } from './components/FlashConfirmModal';
import { AppInstallCard, OfflineBanner } from './components/AppInstallCard';
import { AdbFastbootView } from './components/AdbFastbootView';
import {
  AppTab,
  ConnectionStatus,
  DeviceConnectionState,
  FIRMWARE_SLOTS,
  FirmwareSlotKey,
  FlashProgressState,
  LogEntry,
  LogLevel,
  OdinOptions,
  PitData,
  SlotFileState,
} from './types/odin';
import {
  getWebUsbManager,
  listAuthorizedUsbDevices,
  OdinWebUsbSession,
  runPracticeFlash,
  runPracticePitDump,
  SAMSUNG_VENDOR_ID,
  WebUSBDevice,
} from './protocol/odinWebUsb';
import {
  inspectUsbCoreProtocol,
  requestCoreAndroidUsbDevice,
} from './protocol/usbCoreDetector';
import { AdbWebUsbSession } from './protocol/adbWebUsb';
import { FastbootWebUsbSession } from './protocol/fastbootWebUsb';
import { matchFileToPit, parsePitBuffer } from './protocol/pitParser';
import { buildPracticeTarFile, parseFirmwarePackage } from './protocol/tarParser';
import { nowTimestamp } from './utils/formatters';

function createEmptySlot(slot: FirmwareSlotKey): SlotFileState {
  return {
    slot,
    file: null,
    fileName: '',
    fileSize: 0,
    enabled: false,
    isTar: false,
    isMd5Package: false,
    md5DeclaredHash: null,
    isHomeCsc: false,
    entries: [],
    parseStatus: 'empty',
    parseError: null,
  };
}

function createInitialSlots(): Record<FirmwareSlotKey, SlotFileState> {
  return {
    [FirmwareSlotKey.BL]: createEmptySlot(FirmwareSlotKey.BL),
    [FirmwareSlotKey.AP]: createEmptySlot(FirmwareSlotKey.AP),
    [FirmwareSlotKey.CP]: createEmptySlot(FirmwareSlotKey.CP),
    [FirmwareSlotKey.CSC]: createEmptySlot(FirmwareSlotKey.CSC),
    [FirmwareSlotKey.USERDATA]: createEmptySlot(FirmwareSlotKey.USERDATA),
  };
}

const INITIAL_CONNECTION: DeviceConnectionState = {
  mode: 'disconnected',
  activeProtocol: 'none',
  status: ConnectionStatus.IDLE,
  usbDeviceName: '',
  manufacturerName: '',
  vendorId: null,
  productId: null,
  serialNumber: '',
  protocolVersion: '',
  driverName: 'هسته یکپارچه Odin + ADB + Fastboot',
  driverProfile: 'آماده شناسایی خودکار',
  maxPacketSize: 131072,
  comSlotLabel: '',
  errorMessage: null,
};

const INITIAL_PROGRESS: FlashProgressState = {
  active: false,
  phaseLabel: '',
  currentSlot: null,
  currentPartition: '',
  currentFileName: '',
  currentFileIndex: 0,
  totalFiles: 0,
  bytesSent: 0,
  totalBytes: 0,
  speedBytesPerSec: 0,
  elapsedMs: 0,
  percent: 0,
};

const INITIAL_OPTIONS: OdinOptions = {
  autoReboot: true,
  fResetTime: true,
  rePartition: false,
  nandErase: false,
  verifyArchiveHeaders: true,
  chunkSizeKb: 512,
  showAllUsbDevices: false,
};

export default function App() {
  const [activeTab, setActiveTab] = useState<AppTab>(AppTab.FLASHER);
  const [adbFastbootSubMode, setAdbFastbootSubMode] = useState<'fastboot' | 'adb'>('fastboot');
  const [theme, setTheme] = useState<'light' | 'dark'>('light');
  const [slots, setSlots] = useState<Record<FirmwareSlotKey, SlotFileState>>(createInitialSlots);
  const [connection, setConnection] = useState<DeviceConnectionState>(INITIAL_CONNECTION);
  const [options, setOptions] = useState<OdinOptions>(INITIAL_OPTIONS);
  const [pit, setPit] = useState<PitData | null>(null);
  const [pitError, setPitError] = useState<string | null>(null);
  const [isReadingPit, setIsReadingPit] = useState(false);
  const [progress, setProgress] = useState<FlashProgressState>(INITIAL_PROGRESS);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [authorizedDevices, setAuthorizedDevices] = useState<WebUSBDevice[]>([]);
  const [logs, setLogs] = useState<LogEntry[]>([
    {
      id: 'init-1',
      timestamp: nowTimestamp(),
      level: 'info',
      message: 'هسته یکپارچه WebUSB (Odin + ADB + Fastboot) آماده شناسایی خودکار گوشی است.',
      detail: 'گوشی مقصد را در هر حالتی (Download Mode، Fastboot یا روشن با USB Debugging) متصل کرده و «اتصال USB» را بزنید.',
    },
  ]);

  const usbSessionRef = useRef<OdinWebUsbSession | null>(null);
  const coreAdbSessionRef = useRef<AdbWebUsbSession | null>(null);
  const coreFastbootSessionRef = useRef<FastbootWebUsbSession | null>(null);
  const abortControllerRef = useRef<AbortController | null>(null);

  // Sync theme class on <html>
  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
  }, [theme]);

  const appendLog = useCallback((level: LogLevel, message: string, detail?: string) => {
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
  }, []);

  // Re-match already loaded slot entries whenever a new PIT table is loaded
  const rematchSlotsWithPit = useCallback((nextPit: PitData) => {
    setSlots((prev) => {
      const updated = { ...prev };
      for (const meta of FIRMWARE_SLOTS) {
        const slot = prev[meta.key];
        if (slot.entries.length > 0) {
          updated[meta.key] = {
            ...slot,
            entries: slot.entries.map((entry) => {
              const matched = matchFileToPit(entry.name, nextPit);
              return {
                ...entry,
                matchedPitId: matched ? matched.partitionId : entry.matchedPitId,
                matchedPartitionName: matched ? matched.partitionName : entry.matchedPartitionName,
              };
            }),
          };
        }
      }
      return updated;
    });
  }, []);

  const refreshAuthorizedDevices = useCallback(async () => {
    const devs = await listAuthorizedUsbDevices();
    setAuthorizedDevices(devs);
  }, []);

  // Listen for physical USB cable connect/disconnect events and check already-authorized devices
  useEffect(() => {
    refreshAuthorizedDevices();
    const usb = getWebUsbManager();
    if (!usb) return;

    const handleConnect = (ev: { device: WebUSBDevice }) => {
      refreshAuthorizedDevices();
      appendLog(
        'info',
        `دستگاه USB جدید متصل شد: ${ev.device.productName || 'USB Device'}`,
        `VID: 0x${ev.device.vendorId.toString(16).toUpperCase()} · PID: 0x${ev.device.productId.toString(16).toUpperCase()}`
      );
    };

    const handleDisconnect = (ev: { device: WebUSBDevice }) => {
      refreshAuthorizedDevices();
      const activeDevice =
        usbSessionRef.current?.getUsbDevice() ??
        coreAdbSessionRef.current?.getUsbDevice() ??
        coreFastbootSessionRef.current?.getUsbDevice();
      if (activeDevice && ev.device === activeDevice) {
        usbSessionRef.current = null;
        coreAdbSessionRef.current = null;
        coreFastbootSessionRef.current = null;
        abortControllerRef.current?.abort();
        setConnection((prev) => ({
          ...INITIAL_CONNECTION,
          errorMessage:
            prev.status === ConnectionStatus.FLASHING
              ? 'کابل USB حین عملیات فلش قطع شد! گوشی را دوباره وارد Download Mode کرده و عملیات را تکرار کنید.'
              : null,
        }));
        setProgress((p) => ({ ...p, active: false }));
        appendLog('warn', 'اتصال فیزیکی USB قطع شد (Removed!).');
      }
    };

    usb.addEventListener('connect', handleConnect);
    usb.addEventListener('disconnect', handleDisconnect);
    return () => {
      usb.removeEventListener('connect', handleConnect);
      usb.removeEventListener('disconnect', handleDisconnect);
    };
  }, [appendLog, refreshAuthorizedDevices]);

  const closeAllCoreSessions = useCallback(async () => {
    if (usbSessionRef.current) {
      await usbSessionRef.current.disconnect(appendLog);
      usbSessionRef.current = null;
    }
    if (coreAdbSessionRef.current) {
      await coreAdbSessionRef.current.disconnect(appendLog);
      coreAdbSessionRef.current = null;
    }
    if (coreFastbootSessionRef.current) {
      await coreFastbootSessionRef.current.disconnect(appendLog);
      coreFastbootSessionRef.current = null;
    }
  }, [appendLog]);

  const openAndHandshakeUsbDevice = async (usbDevice: WebUSBDevice) => {
    await closeAllCoreSessions();

    appendLog(
      'info',
      `دستگاه USB انتخاب شد: ${usbDevice.productName || 'Android USB Device'}`,
      `VID: 0x${usbDevice.vendorId.toString(16).toUpperCase()} · PID: 0x${usbDevice.productId.toString(16).toUpperCase()}`
    );

    setConnection({
      mode: 'webusb',
      activeProtocol: 'none',
      status: ConnectionStatus.HANDSHAKING,
      usbDeviceName: usbDevice.productName || 'Android USB Device',
      manufacturerName: usbDevice.manufacturerName || 'Android',
      vendorId: usbDevice.vendorId,
      productId: usbDevice.productId,
      serialNumber: usbDevice.serialNumber || '',
      protocolVersion: 'تشخیص خودکار پروتکل...',
      driverName: 'هسته یکپارچه Odin + ADB + Fastboot',
      driverProfile: 'در حال بررسی اینترفیس‌های USB...',
      maxPacketSize: 131072,
      comSlotLabel: 'SCANNING',
      errorMessage: null,
    });

    const inspection = await inspectUsbCoreProtocol(usbDevice, appendLog);

    if (inspection.protocol === 'odin') {
      const session = new OdinWebUsbSession(usbDevice);
      const handshake = await session.connectAndHandshake(appendLog);
      usbSessionRef.current = session;

      setConnection({
        mode: 'webusb',
        activeProtocol: 'odin',
        status: ConnectionStatus.CONNECTED,
        usbDeviceName: usbDevice.productName || 'Samsung Download Mode',
        manufacturerName: usbDevice.manufacturerName || inspection.vendorName,
        vendorId: usbDevice.vendorId,
        productId: usbDevice.productId,
        serialNumber: usbDevice.serialNumber || '',
        protocolVersion: handshake.protocolVersion,
        driverName: handshake.driver.driverVersion,
        driverProfile: handshake.driver.profileName,
        maxPacketSize: handshake.maxPacketSize,
        comSlotLabel: 'ID:ODIN-1',
        errorMessage: null,
      });
      return;
    }

    if (inspection.protocol === 'adb') {
      const adbSession = new AdbWebUsbSession(usbDevice);
      const banner = await adbSession.connectAndAuth(appendLog);
      coreAdbSessionRef.current = adbSession;
      const summary = await adbSession.fetchDeviceSummary(banner);

      setConnection({
        mode: 'webusb',
        activeProtocol: 'adb',
        status: ConnectionStatus.CONNECTED,
        usbDeviceName: `${summary.model} (Android ${summary.androidVersion})`,
        manufacturerName: usbDevice.manufacturerName || inspection.vendorName,
        vendorId: usbDevice.vendorId,
        productId: usbDevice.productId,
        serialNumber: usbDevice.serialNumber || summary.deviceCodename,
        protocolVersion: 'Android ADB (RSA-2048)',
        driverName: 'Built-in WebUSB ADB Driver',
        driverProfile: `0xFF/0x42/0x01 · باتری ${summary.batteryLevel}`,
        maxPacketSize: 262144,
        comSlotLabel: 'ID:ADB-1',
        errorMessage: null,
      });
      appendLog(
        'success',
        `گوشی با موفقیت از طریق هسته ADB شناسایی شد (${summary.model}).`,
        'برای فلش در ادین می‌توانید همین حالا دکمه «انتقال خودکار به Download Mode» را بزنید.'
      );
      return;
    }

    if (inspection.protocol === 'fastboot') {
      const fbSession = new FastbootWebUsbSession(usbDevice);
      await fbSession.connect(appendLog);
      coreFastbootSessionRef.current = fbSession;
      const info = await fbSession.getDeviceInfo(appendLog);

      setConnection({
        mode: 'webusb',
        activeProtocol: 'fastboot',
        status: ConnectionStatus.CONNECTED,
        usbDeviceName: `${info.product} (Fastboot)`,
        manufacturerName: usbDevice.manufacturerName || inspection.vendorName,
        vendorId: usbDevice.vendorId,
        productId: usbDevice.productId,
        serialNumber: info.serialNo,
        protocolVersion: 'Android Fastboot',
        driverName: 'Built-in WebUSB Fastboot Driver',
        driverProfile: `0xFF/0x42/0x03 · Bootloader ${info.unlocked === 'yes' ? 'Unlocked' : info.unlocked}`,
        maxPacketSize: info.maxDownloadSize,
        comSlotLabel: 'ID:FB-1',
        errorMessage: null,
      });
      appendLog(
        'success',
        `گوشی با موفقیت از طریق هسته Fastboot شناسایی شد (${info.product}).`,
        'می‌توانید از دکمه «باز کردن فلشر Fastboot» برای فلش ایمیج .img استفاده کنید.'
      );
      return;
    }

    // Close device if it's MTP-only or unrecognized so the OS doesn't stay locked
    try {
      if (usbDevice.opened) await usbDevice.close();
    } catch {
      // ignore
    }

    if (inspection.protocol === 'mtp_only') {
      throw new Error(
        `خبر خوب: کابل OTG سالم است و گوشی ${inspection.vendorName} شناسایی شد! اما گوشی فقط در حالت انتقال فایل (MTP) است. برای اتصال، یا «USB Debugging» را روشن کنید (جهت اتصال ADB) یا گوشی را به صفحه «Downloading...» / «Fastboot» ببرید.`
      );
    }

    throw new Error(
      `گوشی ${inspection.vendorName} روی پورت USB دیده شد (VID 0x${usbDevice.vendorId.toString(16).toUpperCase()} : PID 0x${usbDevice.productId.toString(16).toUpperCase()}) اما هیچ‌کدام از کانال‌های Odin، ADB یا Fastboot روی آن فعال نیست.`
    );
  };

  const handleConnectUsb = async (forceUnfiltered = false) => {
    setConnection((prev) => ({
      ...prev,
      status: ConnectionStatus.CONNECTING,
      errorMessage: null,
    }));

    try {
      const usbDevice = await requestCoreAndroidUsbDevice(
        forceUnfiltered || options.showAllUsbDevices
      );
      await refreshAuthorizedDevices();
      await openAndHandshakeUsbDevice(usbDevice);
    } catch (err) {
      const message = err instanceof Error ? err.message : 'خطا در اتصال WebUSB.';
      await closeAllCoreSessions();
      setConnection({
        ...INITIAL_CONNECTION,
        errorMessage: message,
      });
      appendLog('error', message);
    }
  };

  const handleConnectAuthorizedDevice = async (usbDevice: WebUSBDevice) => {
    setConnection((prev) => ({
      ...prev,
      status: ConnectionStatus.CONNECTING,
      errorMessage: null,
    }));
    try {
      await openAndHandshakeUsbDevice(usbDevice);
    } catch (err) {
      const message = err instanceof Error ? err.message : 'خطا در اتصال مجدد به دستگاه USB.';
      await closeAllCoreSessions();
      setConnection({
        ...INITIAL_CONNECTION,
        errorMessage: message,
      });
      appendLog('error', message);
    }
  };

  const handleCoreReboot = async (target: '' | 'download' | 'bootloader') => {
    try {
      if (coreAdbSessionRef.current) {
        const label =
          target === 'download'
            ? 'Download Mode (Odin)'
            : target === 'bootloader'
            ? 'Fastboot / Bootloader'
            : 'سیستم';
        appendLog('protocol', `ارسال دستور ADB reboot:${target} ← انتقال به ${label}...`);
        await coreAdbSessionRef.current.reboot(target);
        coreAdbSessionRef.current = null;
        setConnection(INITIAL_CONNECTION);
        appendLog(
          'success',
          `گوشی به حالت ${label} هدایت شد. پس از بالا آمدن صفحه، دوباره «اتصال USB» را بزنید.`
        );
      } else if (coreFastbootSessionRef.current) {
        appendLog('protocol', 'ارسال دستور Fastboot reboot...');
        await coreFastbootSessionRef.current.sendCommand('reboot');
        coreFastbootSessionRef.current = null;
        setConnection(INITIAL_CONNECTION);
        appendLog('success', 'دستور ریبوت سیستم به Fastboot ارسال شد.');
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'خطا در ارسال فرمان ریبوت.';
      appendLog('error', msg);
    }
  };

  const handleEnterPracticeMode = async () => {
    await closeAllCoreSessions();

    setConnection({
      mode: 'practice',
      activeProtocol: 'odin',
      status: ConnectionStatus.HANDSHAKING,
      usbDeviceName: 'Galaxy S23 Ultra (SM-S918B · آزمایشی)',
      manufacturerName: 'Samsung (Practice Bench)',
      vendorId: SAMSUNG_VENDOR_ID,
      productId: 0x685d,
      serialNumber: 'SIM-ODIN-001',
      protocolVersion: 'Odin v3.0 (Loke)',
      driverName: 'Samsung User-Space CDC-ACM v1.5',
      driverProfile: 'SAM_ODIN_MAIN (0x04E8:0x685D)',
      maxPacketSize: 1048576,
      comSlotLabel: 'ID:SIM-1',
      errorMessage: null,
    });

    appendLog('protocol', '[آزمایشی] ارسال ODIN ← دریافت پاسخ LOKE از بوت‌لودر شبیه‌سازی‌شده...');
    await new Promise((r) => setTimeout(r, 320));

    setConnection((prev) => ({
      ...prev,
      status: ConnectionStatus.CONNECTED,
    }));
    appendLog(
      'success',
      '[آزمایشی] دستگاه شبیه‌سازی‌شده متصل شد.',
      'می‌توانید فایل‌های واقعی خود را تست کنید یا از دکمه «بارگذاری بسته نمونه آزمایشی» استفاده نمایید.'
    );
  };

  const handleDisconnect = async () => {
    await closeAllCoreSessions();
    if (connection.mode === 'practice') {
      appendLog('info', 'نشست حالت آزمایشی بسته شد.');
    }
    setConnection(INITIAL_CONNECTION);
    setProgress(INITIAL_PROGRESS);
  };

  const handleSelectFile = useCallback(
    async (slotKey: FirmwareSlotKey, file: File) => {
      setSlots((prev) => ({
        ...prev,
        [slotKey]: {
          ...createEmptySlot(slotKey),
          file,
          fileName: file.name,
          fileSize: file.size,
          enabled: true,
          parseStatus: 'parsing',
        },
      }));

      appendLog('info', `در حال تحلیل فایل اسلات ${slotKey}: ${file.name}`);

      try {
        const parsed = await parseFirmwarePackage(file, slotKey, pit);
        setSlots((prev) => ({
          ...prev,
          [slotKey]: {
            slot: slotKey,
            file,
            fileName: file.name,
            fileSize: file.size,
            enabled: true,
            isTar: parsed.isTar,
            isMd5Package: parsed.isMd5Package,
            md5DeclaredHash: parsed.md5DeclaredHash,
            isHomeCsc: parsed.isHomeCsc,
            entries: parsed.entries,
            parseStatus: 'ready',
            parseError: null,
          },
        }));

        appendLog(
          'success',
          `اسلات ${slotKey} آماده است (${parsed.entries.length} پارتیشن شناسایی شد).`,
          parsed.md5DeclaredHash
            ? `امضای MD5 ثبت‌شده: ${parsed.md5DeclaredHash.slice(0, 12)}...`
            : undefined
        );
      } catch (err) {
        const message = err instanceof Error ? err.message : 'خطا در خواندن فایل انتخاب‌شده.';
        setSlots((prev) => ({
          ...prev,
          [slotKey]: {
            ...prev[slotKey],
            enabled: false,
            parseStatus: 'error',
            parseError: message,
          },
        }));
        appendLog('error', `خطا در فایل اسلات ${slotKey}: ${message}`);
      }
    },
    [appendLog, pit]
  );

  const handleLoadPracticeFirmware = async () => {
    const blFile = buildPracticeTarFile('BL_S918BXXU6CXE1_CL28812.tar.md5', [
      { name: 'sboot.bin.lz4', sizeBytes: 1_572_864 },
      { name: 'tzsw.img.lz4', sizeBytes: 786_432 },
      { name: 'vbmeta.img.lz4', sizeBytes: 262_144 },
    ]);
    const apFile = buildPracticeTarFile('AP_S918BXXU6CXE1_CL28812.tar.md5', [
      { name: 'boot.img.lz4', sizeBytes: 2_621_440 },
      { name: 'init_boot.img.lz4', sizeBytes: 1_048_576 },
      { name: 'recovery.img.lz4', sizeBytes: 2_097_152 },
      { name: 'super.img.lz4', sizeBytes: 5_242_880 },
    ]);
    const cpFile = buildPracticeTarFile('CP_S918BXXU6CXE1_MODEM.tar.md5', [
      { name: 'modem.bin.lz4', sizeBytes: 1_835_008 },
    ]);
    const cscFile = buildPracticeTarFile('HOME_CSC_OXM_S918BOXM6CXE1.tar.md5', [
      { name: 'prism.img.lz4', sizeBytes: 1_310_720 },
      { name: 'optics.img.lz4', sizeBytes: 524_288 },
    ]);

    await handleSelectFile(FirmwareSlotKey.BL, blFile);
    await handleSelectFile(FirmwareSlotKey.AP, apFile);
    await handleSelectFile(FirmwareSlotKey.CP, cpFile);
    await handleSelectFile(FirmwareSlotKey.CSC, cscFile);
  };

  const handleToggleSlot = (slotKey: FirmwareSlotKey) => {
    setSlots((prev) => ({
      ...prev,
      [slotKey]: {
        ...prev[slotKey],
        enabled: !prev[slotKey].enabled,
      },
    }));
  };

  const handleClearSlot = (slotKey: FirmwareSlotKey) => {
    setSlots((prev) => ({
      ...prev,
      [slotKey]: createEmptySlot(slotKey),
    }));
    appendLog('info', `فایل اسلات ${slotKey} پاک شد.`);
  };

  const handleResetAll = () => {
    setSlots(createInitialSlots());
    setProgress(INITIAL_PROGRESS);
    setConnection((prev) =>
      prev.mode !== 'disconnected'
        ? { ...prev, status: ConnectionStatus.CONNECTED, errorMessage: null }
        : { ...prev, errorMessage: null }
    );
    appendLog('info', 'همه اسلات‌ها و شمارنده پیشرفت بازنشانی شدند.');
  };

  const handleReadPitFromDevice = async () => {
    if (connection.mode === 'disconnected') return;
    setIsReadingPit(true);
    setPitError(null);

    try {
      const parsedPit =
        connection.mode === 'practice'
          ? await runPracticePitDump(appendLog)
          : await usbSessionRef.current!.dumpPit(appendLog);
      setPit(parsedPit);
      rematchSlotsWithPit(parsedPit);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'خواندن PIT از گوشی با خطا مواجه شد.';
      setPitError(msg);
      appendLog('error', msg);
    } finally {
      setIsReadingPit(false);
    }
  };

  const handleLoadLocalPitFile = async (file: File) => {
    setPitError(null);
    try {
      const buffer = await file.arrayBuffer();
      const parsedPit = parsePitBuffer(buffer, `فایل محلی: ${file.name}`);
      setPit(parsedPit);
      rematchSlotsWithPit(parsedPit);
      appendLog('success', `فایل PIT محلی بارگذاری شد (${parsedPit.entryCount} پارتیشن).`);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'فایل PIT انتخاب‌شده معتبر نیست.';
      setPitError(msg);
      appendLog('error', msg);
    }
  };

  const activeReadySlots = FIRMWARE_SLOTS.map((m) => slots[m.key]).filter(
    (s) => s.enabled && s.file !== null && s.parseStatus === 'ready'
  );

  const handleConfirmFlash = async () => {
    setConfirmOpen(false);
    if (connection.mode === 'disconnected' || activeReadySlots.length === 0) return;

    const controller = new AbortController();
    abortControllerRef.current = controller;

    setConnection((prev) => ({
      ...prev,
      status: ConnectionStatus.FLASHING,
      errorMessage: null,
    }));
    setProgress({
      ...INITIAL_PROGRESS,
      active: true,
      phaseLabel: 'آماده‌سازی کانال انتقال Odin...',
    });

    const callbacks = {
      onLog: appendLog,
      onProgress: (info: Omit<FlashProgressState, 'active' | 'percent'>) => {
        const percent = info.totalBytes > 0 ? (info.bytesSent / info.totalBytes) * 100 : 0;
        setProgress({
          ...info,
          active: true,
          percent,
        });
      },
    };

    try {
      // Ensure PIT is fetched automatically before flashing if available
      let currentPit = pit;
      if (!currentPit) {
        appendLog('info', 'خواندن خودکار جدول PIT برای تطبیق دقیق شناسه پارتیشن‌ها...');
        try {
          currentPit =
            connection.mode === 'practice'
              ? await runPracticePitDump(appendLog)
              : await usbSessionRef.current!.dumpPit(appendLog);
          setPit(currentPit);
          rematchSlotsWithPit(currentPit);
        } catch (pitErr) {
          const warnMsg =
            pitErr instanceof Error ? pitErr.message : 'عدم دسترسی به PIT پیش از فلش';
          appendLog('warn', `ادامه با تطبیق نام استاندارد (${warnMsg})`);
        }
      }

      if (connection.mode === 'practice') {
        await runPracticeFlash(
          activeReadySlots,
          currentPit,
          options,
          callbacks,
          controller.signal
        );
      } else if (usbSessionRef.current) {
        await usbSessionRef.current.flashPackages(
          activeReadySlots,
          currentPit,
          options,
          callbacks,
          controller.signal
        );
      }

      setProgress((prev) => ({
        ...prev,
        active: false,
        phaseLabel: 'فلش با موفقیت به پایان رسید (PASS)',
        percent: 100,
      }));
      setConnection((prev) => ({
        ...prev,
        status: ConnectionStatus.PASS,
      }));
      appendLog(
        'success',
        'عملیات فلش با موفقیت کامل شد (ALL THREADS COMPLETED — PASS!).',
        options.autoReboot
          ? 'گوشی مقصد در حال راه‌اندازی مجدد است؛ تا بالا آمدن کامل صبر کنید.'
          : 'اکنون می‌توانید گوشی مقصد را به صورت دستی ریستارت کنید.'
      );
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'عملیات فلش با خطا مواجه شد.';
      setProgress((prev) => ({
        ...prev,
        active: false,
        phaseLabel: 'توقف با خطا (FAIL)',
      }));
      setConnection((prev) => ({
        ...prev,
        status: ConnectionStatus.FAIL,
        errorMessage: msg,
      }));
      appendLog('error', `FAIL! — ${msg}`);
    } finally {
      abortControllerRef.current = null;
    }
  };

  const handleAbortFlash = () => {
    abortControllerRef.current?.abort();
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100">
      <OfflineBanner />
      <TopBar
        activeTab={activeTab}
        onSelectTab={setActiveTab}
        connection={connection}
        onConnectUsb={() => handleConnectUsb(false)}
        onDisconnect={handleDisconnect}
      />

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-5 sm:py-7 pb-24 md:pb-10">
        {activeTab === AppTab.FLASHER && (
          <div className="space-y-6">
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
              {/* Primary Column: 5 Odin Firmware Slots + Progress + Flash Controls */}
              <div className="lg:col-span-7">
                <FirmwareSlotsPanel
                  slots={slots}
                  connection={connection}
                  progress={progress}
                  onSelectFile={handleSelectFile}
                  onToggleSlot={handleToggleSlot}
                  onClearSlot={handleClearSlot}
                  onResetAll={handleResetAll}
                  onRequestStartFlash={() => setConfirmOpen(true)}
                  onAbortFlash={handleAbortFlash}
                  onLoadPracticeFirmware={handleLoadPracticeFirmware}
                />
              </div>

              {/* Secondary Column: Target Device Status (ID:COM) + Protocol Log */}
              <div className="lg:col-span-5">
                <DeviceStatusPanel
                  connection={connection}
                  pit={pit}
                  logs={logs}
                  isReadingPit={isReadingPit}
                  authorizedDevices={authorizedDevices}
                  onConnectUsb={() => handleConnectUsb(false)}
                  onConnectUsbUnfiltered={() => handleConnectUsb(true)}
                  onConnectAuthorizedDevice={handleConnectAuthorizedDevice}
                  onRefreshAuthorizedDevices={refreshAuthorizedDevices}
                  onEnterPracticeMode={handleEnterPracticeMode}
                  onReadPit={handleReadPitFromDevice}
                  onCoreReboot={handleCoreReboot}
                  onOpenAdbFastbootTab={async () => {
                    const targetMode = connection.activeProtocol === 'adb' ? 'adb' : 'fastboot';
                    await closeAllCoreSessions();
                    setConnection(INITIAL_CONNECTION);
                    setAdbFastbootSubMode(targetMode);
                    setActiveTab(AppTab.ADB_FASTBOOT);
                  }}
                  onClearLogs={() => setLogs([])}
                />
              </div>
            </div>

            <AppInstallCard />
          </div>
        )}

        {activeTab === AppTab.ADB_FASTBOOT && (
          <AdbFastbootView initialSubMode={adbFastbootSubMode} />
        )}

        {activeTab === AppTab.PIT && (
          <PitInspectorView
            pit={pit}
            connection={connection}
            isReadingPit={isReadingPit}
            pitError={pitError}
            onReadPitFromDevice={handleReadPitFromDevice}
            onLoadLocalPitFile={handleLoadLocalPitFile}
          />
        )}

        {activeTab === AppTab.OPTIONS && (
          <OdinOptionsView
            options={options}
            onChangeOptions={setOptions}
            theme={theme}
            onToggleTheme={() => setTheme((t) => (t === 'light' ? 'dark' : 'light'))}
            connectionMode={connection.mode}
            onEnterPracticeMode={handleEnterPracticeMode}
            onDisconnect={handleDisconnect}
          />
        )}

        {activeTab === AppTab.GUIDE && <OtgGuideView />}
      </main>

      <FlashConfirmModal
        open={confirmOpen}
        connection={connection}
        activeSlots={activeReadySlots}
        options={options}
        onCancel={() => setConfirmOpen(false)}
        onConfirm={handleConfirmFlash}
      />
    </div>
  );
}
