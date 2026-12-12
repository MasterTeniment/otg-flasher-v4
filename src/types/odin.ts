export enum FirmwareSlotKey {
  BL = 'BL',
  AP = 'AP',
  CP = 'CP',
  CSC = 'CSC',
  USERDATA = 'USERDATA',
}

export enum AppTab {
  FLASHER = 'flasher',
  ADB_FASTBOOT = 'adb_fastboot',
  PIT = 'pit',
  OPTIONS = 'options',
  GUIDE = 'guide',
}

export enum ConnectionStatus {
  IDLE = 'idle',
  CONNECTING = 'connecting',
  HANDSHAKING = 'handshaking',
  CONNECTED = 'connected',
  FLASHING = 'flashing',
  PASS = 'pass',
  FAIL = 'fail',
}

export type ConnectionMode = 'disconnected' | 'webusb' | 'practice';

export interface TarEntryInfo {
  name: string;
  dataOffset: number;
  size: number;
  isLz4: boolean;
  slotKey: FirmwareSlotKey;
  matchedPitId: number | null;
  matchedPartitionName: string | null;
}

export interface SlotFileState {
  slot: FirmwareSlotKey;
  file: File | null;
  fileName: string;
  fileSize: number;
  enabled: boolean;
  isTar: boolean;
  isMd5Package: boolean;
  md5DeclaredHash: string | null;
  isHomeCsc: boolean;
  entries: TarEntryInfo[];
  parseStatus: 'empty' | 'parsing' | 'ready' | 'error';
  parseError: string | null;
}

export interface PitEntry {
  binaryType: number; // 0 = AP, 1 = CP
  deviceType: number; // 2 = eMMC/MMC, 8 = UFS
  partitionId: number;
  attributes: number;
  updateAttributes: number;
  blockSizeOrOffset: number;
  blockCount: number;
  fileOffset: number;
  fileSize: number;
  partitionName: string;
  flashFilename: string;
  fotaFilename: string;
}

export interface PitData {
  magic: number;
  entryCount: number;
  comTar2: string;
  cpuBlId: string;
  luCount: number;
  sourceLabel: string;
  entries: PitEntry[];
}

export interface OdinOptions {
  autoReboot: boolean;
  fResetTime: boolean;
  rePartition: boolean;
  nandErase: boolean;
  verifyArchiveHeaders: boolean;
  chunkSizeKb: 128 | 512 | 1024;
  showAllUsbDevices: boolean;
}

export type ActiveCoreProtocol = 'none' | 'odin' | 'adb' | 'fastboot';

export interface DeviceConnectionState {
  mode: ConnectionMode;
  activeProtocol: ActiveCoreProtocol;
  status: ConnectionStatus;
  usbDeviceName: string;
  manufacturerName: string;
  vendorId: number | null;
  productId: number | null;
  serialNumber: string;
  protocolVersion: string;
  driverName: string;
  driverProfile: string;
  maxPacketSize: number;
  comSlotLabel: string;
  errorMessage: string | null;
}

export interface FlashProgressState {
  active: boolean;
  phaseLabel: string;
  currentSlot: FirmwareSlotKey | null;
  currentPartition: string;
  currentFileName: string;
  currentFileIndex: number;
  totalFiles: number;
  bytesSent: number;
  totalBytes: number;
  speedBytesPerSec: number;
  elapsedMs: number;
  percent: number;
}

export type LogLevel = 'info' | 'success' | 'warn' | 'error' | 'protocol';

export interface LogEntry {
  id: string;
  timestamp: string;
  level: LogLevel;
  message: string;
  detail?: string;
}

export interface SlotMetadata {
  key: FirmwareSlotKey;
  titleFa: string;
  subtitleFa: string;
  examplePrefix: string;
  acceptHint: string;
}

export const FIRMWARE_SLOTS: SlotMetadata[] = [
  {
    key: FirmwareSlotKey.BL,
    titleFa: 'بوت‌لودر',
    subtitleFa: 'فایل راه‌انداز اولیه دستگاه و امنیت بوت',
    examplePrefix: 'BL_S918BXX...',
    acceptHint: '.tar, .tar.md5, .bin',
  },
  {
    key: FirmwareSlotKey.AP,
    titleFa: 'سیستم‌عامل اصلی',
    subtitleFa: 'پارتیشن‌های اصلی اندروید، کرنل و ریکاوری (حجیم‌ترین فایل)',
    examplePrefix: 'AP_S918BXX...',
    acceptHint: '.tar, .tar.md5, .img, .lz4',
  },
  {
    key: FirmwareSlotKey.CP,
    titleFa: 'مودم و شبکه',
    subtitleFa: 'فریمور آنتن، باند پایه (Baseband) و ارتباطات سلولی',
    examplePrefix: 'CP_S918BXX...',
    acceptHint: '.tar, .tar.md5, .bin',
  },
  {
    key: FirmwareSlotKey.CSC,
    titleFa: 'تنظیمات منطقه',
    subtitleFa: 'فایل HOME_CSC اطلاعات را حفظ می‌کند؛ فایل CSC معمولی دستگاه را ریست فکتوری می‌کند',
    examplePrefix: 'HOME_CSC_OXM... یا CSC_OXM...',
    acceptHint: '.tar, .tar.md5',
  },
  {
    key: FirmwareSlotKey.USERDATA,
    titleFa: 'داده اپراتور (اختیاری)',
    subtitleFa: 'پیکربندی اختصاصی اپراتورها — در اغلب فلش‌های استاندارد خالی می‌ماند',
    examplePrefix: 'USERDATA_...',
    acceptHint: '.tar, .tar.md5, .img',
  },
];
