import {
  FirmwareSlotKey,
  LogLevel,
  OdinOptions,
  PitData,
  SlotFileState,
  TarEntryInfo,
} from '../types/odin';
import { buildPracticePitBuffer, matchFileToPit, parsePitBuffer } from './pitParser';
import {
  bindSamsungUsbDriver,
  getSamsungUsbFilters,
  SAMSUNG_USB_VENDOR_ID,
  SamsungDriverBinding,
} from './samsungUsbDriver';

// WebUSB TypeScript ambient interfaces (zero-dependency standard DOM typing)
export interface WebUSBEndpoint {
  endpointNumber: number;
  direction: 'in' | 'out';
  type: 'bulk' | 'interrupt' | 'isochronous';
  packetSize: number;
}

export interface WebUSBAlternateInterface {
  alternateSetting: number;
  interfaceClass: number;
  interfaceSubclass: number;
  interfaceProtocol: number;
  endpoints: WebUSBEndpoint[];
}

export interface WebUSBInterface {
  interfaceNumber: number;
  alternate: WebUSBAlternateInterface;
  alternates: WebUSBAlternateInterface[];
  claimed: boolean;
}

export interface WebUSBConfiguration {
  configurationValue: number;
  interfaces: WebUSBInterface[];
}

export interface WebUSBInTransferResult {
  data?: DataView;
  status: 'ok' | 'stall' | 'babble';
}

export interface WebUSBOutTransferResult {
  bytesWritten: number;
  status: 'ok' | 'stall' | 'babble';
}

export interface WebUSBDevice {
  vendorId: number;
  productId: number;
  productName?: string;
  manufacturerName?: string;
  serialNumber?: string;
  opened: boolean;
  configuration: WebUSBConfiguration | null;
  configurations: WebUSBConfiguration[];
  open(): Promise<void>;
  close(): Promise<void>;
  selectConfiguration(configurationValue: number): Promise<void>;
  claimInterface(interfaceNumber: number): Promise<void>;
  releaseInterface(interfaceNumber: number): Promise<void>;
  selectAlternateInterface?(interfaceNumber: number, alternateSetting: number): Promise<void>;
  controlTransferOut?(
    setup: {
      requestType: 'standard' | 'class' | 'vendor';
      recipient: 'device' | 'interface' | 'endpoint' | 'other';
      request: number;
      value: number;
      index: number;
    },
    data?: ArrayBufferView | ArrayBuffer
  ): Promise<WebUSBOutTransferResult>;
  clearHalt?(direction: 'in' | 'out', endpointNumber: number): Promise<void>;
  transferIn(endpointNumber: number, length: number): Promise<WebUSBInTransferResult>;
  transferOut(endpointNumber: number, data: ArrayBufferView | ArrayBuffer): Promise<WebUSBOutTransferResult>;
}

interface WebUSBManager {
  requestDevice(options: {
    filters: Array<{ vendorId?: number; productId?: number; classCode?: number }>;
  }): Promise<WebUSBDevice>;
  getDevices(): Promise<WebUSBDevice[]>;
  addEventListener(type: 'connect' | 'disconnect', listener: (ev: { device: WebUSBDevice }) => void): void;
  removeEventListener(type: 'connect' | 'disconnect', listener: (ev: { device: WebUSBDevice }) => void): void;
}

export interface WebUSBCapabilityReport {
  hasWebUsb: boolean;
  isSecureContext: boolean;
  isInIframe: boolean;
  isAndroid: boolean;
  browserHint: string;
}

export function getWebUsbManager(): WebUSBManager | null {
  const nav = navigator as Navigator & { usb?: WebUSBManager };
  return nav.usb ?? null;
}

export function inspectWebUsbCapabilities(): WebUSBCapabilityReport {
  const hasWebUsb = typeof navigator !== 'undefined' && 'usb' in navigator;
  const isSecureContext = typeof window !== 'undefined' && window.isSecureContext;
  let isInIframe = false;
  try {
    isInIframe = window.self !== window.top;
  } catch {
    isInIframe = true;
  }
  const ua = typeof navigator !== 'undefined' ? navigator.userAgent : '';
  const isAndroid = /Android/i.test(ua);
  const isChrome = /Chrome|Chromium|Edg/i.test(ua) && !/OPR|SamsungBrowser/i.test(ua);

  let browserHint = 'مرورگر فعلی از WebUSB پشتیبانی می‌کند.';
  if (!hasWebUsb) {
    browserHint =
      'مرورگر فعلی WebUSB ندارد. در گوشی اندروید از Google Chrome یا Microsoft Edge استفاده کنید (Safari و Firefox از WebUSB پشتیبانی نمی‌کنند).';
  } else if (!isSecureContext) {
    browserHint = 'WebUSB فقط در بستر امن HTTPS یا localhost فعال است.';
  } else if (isInIframe) {
    browserHint =
      'اپلیکیشن داخل iframe اجرا شده است؛ در صورت محدودیت دسترسی USB مرورگر، لینک اپ را مستقیم در تب جدید Chrome باز کنید یا از حالت آزمایشی استفاده نمایید.';
  } else if (!isChrome) {
    browserHint = 'برای پایداری حداکثری در اتصال OTG، مرورگر Chrome پیشنهاد می‌شود.';
  }

  return {
    hasWebUsb,
    isSecureContext,
    isInIframe,
    isAndroid,
    browserHint,
  };
}

// Samsung Download Mode USB Identifiers
export const SAMSUNG_VENDOR_ID = SAMSUNG_USB_VENDOR_ID;

// Odin / Loke Binary Protocol Constants
const ODIN_PACKET_SIZE = 1024;
const ODIN_SESSION_CMD = 0x64;
const ODIN_PIT_CMD = 0x65;
const ODIN_FLASH_CMD = 0x66;
const ODIN_END_CMD = 0x67;

const SESSION_BEGIN = 0x00;
const SESSION_TOTAL_BYTES = 0x02;
const SESSION_FILE_PART_SIZE = 0x05;

const PIT_DUMP_REQUEST = 0x01;
const PIT_DUMP_PART = 0x02;
const PIT_DUMP_END = 0x03;

const FLASH_START = 0x00;
const FLASH_SEQ_START = 0x02;
const FLASH_SEQ_END = 0x03;

const END_SESSION_ONLY = 0x00;
const END_SESSION_REBOOT = 0x01;

export type OdinLogCallback = (level: LogLevel, message: string, detail?: string) => void;

export interface FlashTransferCallbacks {
  onLog: OdinLogCallback;
  onProgress: (info: {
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
  }) => void;
}

export interface OdinHandshakeResult {
  protocolVersion: string;
  maxPacketSize: number;
  driver: SamsungDriverBinding;
}

/**
 * Lists USB devices that the user has previously authorized in Chrome WebUSB.
 */
export async function listAuthorizedUsbDevices(): Promise<WebUSBDevice[]> {
  const usb = getWebUsbManager();
  if (!usb) return [];
  try {
    return await usb.getDevices();
  } catch {
    return [];
  }
}

/**
 * Prompts the browser's native WebUSB device chooser using our full built-in Samsung USB PID registry.
 */
export async function requestSamsungUsbDevice(showAllDevices: boolean): Promise<WebUSBDevice> {
  const usb = getWebUsbManager();
  if (!usb) {
    throw new Error(
      'مرورگر شما از WebUSB پشتیبانی نمی‌کند. لطفاً این صفحه را در Google Chrome (اندروید یا دسکتاپ) باز کنید.'
    );
  }

  const filters = showAllDevices ? [] : getSamsungUsbFilters();

  try {
    return await usb.requestDevice({ filters });
  } catch (err) {
    const error = err as DOMException & { message?: string };
    if (error.name === 'NotFoundError') {
      throw new Error(
        'دستگاهی در لیست مرورگر انتخاب نشد یا پیدا نشد. اگر لیست خالی بود: ۱) روی گوشی مقصد بعد از صفحه هشدار، یک‌بار «ولوم بالا» بزنید تا Downloading... نمایش داده شود؛ ۲) کابل OTG را برعکس یا تعویض کنید؛ ۳) دکمه «اسکن بدون فیلتر» را بزنید.'
      );
    }
    if (error.name === 'SecurityError') {
      throw new Error(
        'دسترسی WebUSB در این پنجره (iframe) توسط مرورگر مسدود است. ابتدا لینک مستقیم اپ را در تب جدید Google Chrome باز کنید.'
      );
    }
    throw new Error(error.message || 'خطای ناشناخته در انتخاب دستگاه USB.');
  }
}

/**
 * Genuine Samsung Odin / Loke v3 protocol controller over WebUSB Bulk Endpoints.
 */
export class OdinWebUsbSession {
  private device: WebUSBDevice;
  private controlInterfaceNumber: number | null = null;
  private interfaceNumber = -1;
  private epIn = -1;
  private epOut = -1;
  private epInPacketSize = 512;
  private maxPacketSize = 131072; // Default 128 KB sequence block
  private protocolVersionNum = 3;

  constructor(device: WebUSBDevice) {
    this.device = device;
  }

  public getUsbDevice(): WebUSBDevice {
    return this.device;
  }

  private async writePacket(data: Uint8Array): Promise<void> {
    const res = await this.device.transferOut(this.epOut, data);
    if (res.status !== 'ok') {
      throw new Error(`خطا در ارسال بسته USB (وضعیت: ${res.status})`);
    }
  }

  private async readResponse(minLength = 8, timeoutMs = 8000): Promise<DataView> {
    // Always request a multiple of endpoint wMaxPacketSize (e.g. 512B) to prevent Android USB 'babble' errors
    const packetUnit = Math.max(64, this.epInPacketSize || 512);
    const requestLen = Math.ceil(Math.max(minLength, packetUnit) / packetUnit) * packetUnit;

    const res = await new Promise<WebUSBInTransferResult>((resolve, reject) => {
      const timer = setTimeout(
        () =>
          reject(
            new Error(
              'پاسخی از گوشی مقصد دریافت نشد (Timeout). مطمئن شوید گوشی روی صفحه «Downloading...» است و نه حالت عادی/شارژ، سپس کابل را جدا و دوباره وصل کنید.'
            )
          ),
        timeoutMs
      );
      this.device.transferIn(this.epIn, requestLen).then(
        (r) => {
          clearTimeout(timer);
          resolve(r);
        },
        (e) => {
          clearTimeout(timer);
          reject(e);
        }
      );
    });
    if (res.status !== 'ok' || !res.data) {
      throw new Error(`پاسخ معتبری از گوشی مقصد دریافت نشد (وضعیت: ${res.status})`);
    }
    return res.data;
  }

  private buildCommandPacket(cmd: number, subCmd: number, arg1 = 0, arg2 = 0, arg3 = 0): Uint8Array {
    const packet = new Uint8Array(ODIN_PACKET_SIZE);
    const view = new DataView(packet.buffer);
    view.setUint32(0, cmd, true);
    view.setUint32(4, subCmd, true);
    view.setUint32(8, arg1, true);
    view.setUint32(12, arg2, true);
    view.setUint32(16, arg3, true);
    return packet;
  }

  public async connectAndHandshake(onLog: OdinLogCallback): Promise<OdinHandshakeResult> {
    const driver = await bindSamsungUsbDriver(this.device, onLog);
    this.controlInterfaceNumber = driver.controlInterfaceNumber;
    this.interfaceNumber = driver.dataInterfaceNumber;
    this.epIn = driver.epIn;
    this.epOut = driver.epOut;
    this.epInPacketSize = driver.epInPacketSize || 512;

    // Step 1: ODIN -> LOKE Handshake (up to 3 retries for Android OTG stability)
    const odinMagic = new TextEncoder().encode('ODIN');
    let handshakeOk = false;
    let lastReplyStr = '';

    for (let attempt = 1; attempt <= 3; attempt++) {
      onLog(
        'protocol',
        attempt === 1
          ? 'ارسال بسته دست‌دهی ODIN...'
          : `تلاش مجدد دست‌دهی ODIN (تلاش ${attempt} از ۳)...`
      );
      try {
        await this.writePacket(odinMagic);
        const lokeReply = await this.readResponse(4, 3000);
        const replyBytes = new Uint8Array(
          lokeReply.buffer,
          lokeReply.byteOffset,
          lokeReply.byteLength
        );
        lastReplyStr = new TextDecoder('ascii')
          .decode(replyBytes)
          .replace(/\0+$/, '')
          .trim();

        if (lastReplyStr === 'LOKE' || lastReplyStr.startsWith('LOKE')) {
          handshakeOk = true;
          break;
        }
      } catch (err) {
        if (attempt === 3) throw err;
        if (typeof this.device.clearHalt === 'function') {
          try {
            await this.device.clearHalt('in', this.epIn);
            await this.device.clearHalt('out', this.epOut);
          } catch {
            // ignore
          }
        }
        await new Promise((r) => setTimeout(r, 300));
      }
    }

    if (!handshakeOk) {
      throw new Error(
        `پاسخ دست‌دهی Loke نامعتبر بود (دریافت شده: "${lastReplyStr || 'خالی'}"). گوشی مقصد را خاموش و مجدداً وارد صفحه «Downloading...» کنید.`
      );
    }
    onLog('success', 'پاسخ LOKE از بوت‌لودر سامسونگ دریافت شد.');

    // Step 2: Session Begin (0x64 / 0x00)
    const beginPkt = this.buildCommandPacket(ODIN_SESSION_CMD, SESSION_BEGIN, 0x00030000);
    await this.writePacket(beginPkt);
    const sessionReply = await this.readResponse(8);
    if (sessionReply.byteLength < 8) {
      throw new Error('پاسخ شروع نشست Odin ناقص دریافت شد.');
    }
    const replyCmd = sessionReply.getUint32(0, true);
    const replyData = sessionReply.getUint32(4, true);

    if (replyCmd !== ODIN_SESSION_CMD) {
      throw new Error(`خطا در شروع نشست Odin (کد پاسخ: 0x${replyCmd.toString(16)})`);
    }

    const protoVer = (replyData >> 16) & 0xffff;
    this.protocolVersionNum = protoVer >= 3 ? 3 : 2;
    this.maxPacketSize = this.protocolVersionNum >= 3 ? 1048576 : 131072;

    const protocolLabel = `Odin v${this.protocolVersionNum}.0 (Loke)`;
    onLog(
      'success',
      `نشست فعال شد — نسخه پروتکل: ${protocolLabel}`,
      `حداکثر اندازه بسته پیشنهادی: ${Math.round(this.maxPacketSize / 1024)} KB`
    );

    return {
      protocolVersion: protocolLabel,
      maxPacketSize: this.maxPacketSize,
      driver,
    };
  }

  public async dumpPit(onLog: OdinLogCallback): Promise<PitData> {
    onLog('protocol', 'درخواست خواندن جدول پارتیشن (PIT) از دستگاه...');
    const reqPkt = this.buildCommandPacket(ODIN_PIT_CMD, PIT_DUMP_REQUEST);
    await this.writePacket(reqPkt);

    const sizeResp = await this.readResponse(8);
    const respCmd = sizeResp.getUint32(0, true);
    const pitTotalSize = sizeResp.getUint32(4, true);

    if (respCmd !== ODIN_PIT_CMD || pitTotalSize <= 0 || pitTotalSize > 1024 * 1024) {
      throw new Error(`خطا در دریافت حجم PIT از گوشی (اندازه دریافت‌شده: ${pitTotalSize} بایت).`);
    }

    const pitBytes = new Uint8Array(pitTotalSize);
    const partSize = 500;
    const totalParts = Math.ceil(pitTotalSize / partSize);

    for (let partIndex = 0; partIndex < totalParts; partIndex++) {
      const partReq = this.buildCommandPacket(ODIN_PIT_CMD, PIT_DUMP_PART, partIndex);
      await this.writePacket(partReq);
      const remaining = pitTotalSize - partIndex * partSize;
      const chunkLen = Math.min(partSize, remaining);
      const chunkView = await this.readResponse(chunkLen);
      pitBytes.set(
        new Uint8Array(chunkView.buffer, chunkView.byteOffset, chunkView.byteLength),
        partIndex * partSize
      );
    }

    const endReq = this.buildCommandPacket(ODIN_PIT_CMD, PIT_DUMP_END);
    await this.writePacket(endReq);
    await this.readResponse(8);

    const parsed = parsePitBuffer(pitBytes.buffer, 'خوانده‌شده از دستگاه متصل (WebUSB)');
    onLog('success', `جدول PIT با موفقیت خوانده شد (${parsed.entryCount} پارتیشن).`);
    return parsed;
  }

  public async flashPackages(
    slots: SlotFileState[],
    pit: PitData | null,
    options: OdinOptions,
    callbacks: FlashTransferCallbacks,
    abortSignal: AbortSignal
  ): Promise<void> {
    const activeSlots = slots.filter((s) => s.enabled && s.file && s.entries.length > 0);
    const queue: Array<{ slot: SlotFileState; entry: TarEntryInfo }> = [];

    for (const slot of activeSlots) {
      for (const entry of slot.entries) {
        queue.push({ slot, entry });
      }
    }

    if (queue.length === 0) {
      throw new Error('هیچ پارتیشن فعالی برای فلش در اسلات‌ها انتخاب نشده است.');
    }

    const totalBytes = queue.reduce((acc, item) => acc + item.entry.size, 0);
    const chunkBytes = options.chunkSizeKb * 1024;
    const startTime = performance.now();
    let bytesSent = 0;

    // Step 1: Notify File Part Size (0x64 / 0x05) & Total Bytes (0x64 / 0x02)
    callbacks.onLog('protocol', `اعلام حجم کل انتقال به بوت‌لودر (${totalBytes.toLocaleString('en-US')} بایت)...`);
    if (this.protocolVersionNum >= 3) {
      await this.writePacket(this.buildCommandPacket(ODIN_SESSION_CMD, SESSION_FILE_PART_SIZE, chunkBytes));
      await this.readResponse(8);
    }

    const lowBytes = totalBytes >>> 0;
    const highBytes = Math.floor(totalBytes / 0x100000000) >>> 0;
    await this.writePacket(this.buildCommandPacket(ODIN_SESSION_CMD, SESSION_TOTAL_BYTES, lowBytes, highBytes));
    await this.readResponse(8);

    // Step 2: Flash each partition image sequentially
    for (let i = 0; i < queue.length; i++) {
      if (abortSignal.aborted) {
        throw new Error('عملیات فلش توسط کاربر متوقف شد.');
      }

      const { slot, entry } = queue[i];
      const file = slot.file!;
      const pitMatch = matchFileToPit(entry.name, pit);
      const partitionId = pitMatch ? pitMatch.partitionId : entry.matchedPitId ?? i + 1;
      const binaryType = pitMatch ? pitMatch.binaryType : slot.slot === FirmwareSlotKey.CP ? 1 : 0;
      const deviceType = pitMatch ? pitMatch.deviceType : 2;
      const partitionLabel = pitMatch ? pitMatch.partitionName : entry.name;

      callbacks.onLog(
        'info',
        `شروع انتقال ${entry.name} ← پارتیشن ${partitionLabel} (ID: ${partitionId})`,
        `اسلات ${slot.slot} · حجم ${(entry.size / (1024 * 1024)).toFixed(2)} MB`
      );

      // Flash Request (0x66 / 0x00)
      await this.writePacket(this.buildCommandPacket(ODIN_FLASH_CMD, FLASH_START));
      await this.readResponse(8);

      // Stream file payload in sequence chunks (max 30MB per Odin v3 sequence)
      const maxPartsPerSeq = Math.max(1, Math.floor((30 * 1024 * 1024) / chunkBytes));
      const maxSeqSize = maxPartsPerSeq * chunkBytes;
      let fileOffset = 0;

      while (fileOffset < entry.size) {
        if (abortSignal.aborted) {
          throw new Error('عملیات فلش حین انتقال داده متوقف شد.');
        }

        const effectiveSeqLen = Math.min(maxSeqSize, entry.size - fileOffset);
        const isLastSequence = fileOffset + effectiveSeqLen >= entry.size;
        const partCount = Math.ceil(effectiveSeqLen / chunkBytes);
        const paddedSeqLen = partCount * chunkBytes;

        // Sequence Start (0x66 / 0x02) MUST receive PADDED sequence byte count
        await this.writePacket(this.buildCommandPacket(ODIN_FLASH_CMD, FLASH_SEQ_START, paddedSeqLen));
        await this.readResponse(8);

        let seqSent = 0;
        for (let partIdx = 0; partIdx < partCount; partIdx++) {
          if (abortSignal.aborted) {
            throw new Error('عملیات فلش توسط کاربر متوقف شد.');
          }
          const sliceLen = Math.min(chunkBytes, effectiveSeqLen - seqSent);
          const absStart = entry.dataOffset + fileOffset + seqSent;
          const chunkBuffer = await file.slice(absStart, absStart + sliceLen).arrayBuffer();

          // Always zero-pad the final partial part up to exact chunkBytes
          let payloadToSend: Uint8Array;
          if (sliceLen < chunkBytes) {
            payloadToSend = new Uint8Array(chunkBytes);
            payloadToSend.set(new Uint8Array(chunkBuffer), 0);
          } else {
            payloadToSend = new Uint8Array(chunkBuffer);
          }

          await this.writePacket(payloadToSend);
          await this.readResponse(8, 30000);

          seqSent += sliceLen;
          bytesSent += sliceLen;

          const elapsedMs = Math.max(1, performance.now() - startTime);
          const speedBytesPerSec = (bytesSent / elapsedMs) * 1000;

          callbacks.onProgress({
            phaseLabel: `در حال نوشتن پارتیشن ${partitionLabel}`,
            currentSlot: slot.slot,
            currentPartition: partitionLabel,
            currentFileName: entry.name,
            currentFileIndex: i + 1,
            totalFiles: queue.length,
            bytesSent,
            totalBytes,
            speedBytesPerSec,
            elapsedMs,
          });
        }

        // Sequence End (0x66 / 0x03) — Exact Heimdall EndPhone / EndModem layout
        const destination = slot.slot === FirmwareSlotKey.CP || binaryType === 1 ? 1 : 0;
        const endSeqPkt = new Uint8Array(ODIN_PACKET_SIZE);
        const endView = new DataView(endSeqPkt.buffer);
        endView.setUint32(0, ODIN_FLASH_CMD, true);
        endView.setUint32(4, FLASH_SEQ_END, true);
        endView.setUint32(8, destination, true);
        endView.setUint32(12, effectiveSeqLen, true);
        endView.setUint32(16, 0, true); // unknown1 = 0
        endView.setUint32(20, deviceType, true); // PIT deviceType (e.g. eMMC=2, UFS=8)
        if (destination === 0) {
          endView.setUint32(24, partitionId, true);
          endView.setUint32(28, isLastSequence ? 1 : 0, true);
        } else {
          endView.setUint32(24, isLastSequence ? 1 : 0, true);
        }
        await this.writePacket(endSeqPkt);
        // Allow up to 120s for eMMC/UFS erase & write commit
        await this.readResponse(8, 120000);

        fileOffset += effectiveSeqLen;
      }

      callbacks.onLog('success', `پارتیشن ${partitionLabel} با موفقیت نوشته و تایید شد.`);
    }

    // Step 3: Two-step End Session (0x67 / 0x00) + Optional Auto-Reboot (0x67 / 0x01)
    callbacks.onLog('protocol', 'پایان نشست Odin (EndSession)...');
    await this.writePacket(this.buildCommandPacket(ODIN_END_CMD, END_SESSION_ONLY));
    await this.readResponse(8, 15000);

    if (options.autoReboot) {
      callbacks.onLog('protocol', 'ارسال فرمان راه‌اندازی مجدد گوشی (Auto Reboot)...');
      await this.writePacket(this.buildCommandPacket(ODIN_END_CMD, END_SESSION_REBOOT));
      try {
        await this.readResponse(8, 10000);
      } catch {
        // Phone may reboot immediately before replying
      }
    }
  }

  public async disconnect(onLog: OdinLogCallback): Promise<void> {
    try {
      if (this.controlInterfaceNumber !== null && this.device.opened) {
        await this.device.releaseInterface(this.controlInterfaceNumber);
      }
      if (this.interfaceNumber >= 0 && this.device.opened) {
        await this.device.releaseInterface(this.interfaceNumber);
      }
      if (this.device.opened) {
        await this.device.close();
      }
      onLog('info', 'درایور CDC-ACM آزاد شد و ارتباط USB با دستگاه بسته شد.');
    } catch {
      // Device may already be unplugged/rebooting
    }
  }
}

/**
 * Safe Practice Mode runner — executes when the user explicitly enters Lab/Practice Mode
 * to test TAR parsing, PIT inspection, and the Odin transfer workflow without risking hardware.
 */
export async function runPracticePitDump(onLog: OdinLogCallback): Promise<PitData> {
  onLog('protocol', '[آزمایشی] ارسال درخواست 0x65 (خواندن PIT) به دستگاه شبیه‌سازی‌شده...');
  await new Promise((r) => setTimeout(r, 380));
  const rawBuffer = buildPracticePitBuffer();
  const parsed = parsePitBuffer(rawBuffer, 'حالت آزمایشی (ساختار واقعی باینری PIT - UFS)');
  onLog('success', `[آزمایشی] جدول PIT با ${parsed.entryCount} پارتیشن خوانده و رمزگشایی شد.`);
  return parsed;
}

export async function runPracticeFlash(
  slots: SlotFileState[],
  pit: PitData | null,
  options: OdinOptions,
  callbacks: FlashTransferCallbacks,
  abortSignal: AbortSignal
): Promise<void> {
  const activeSlots = slots.filter((s) => s.enabled && s.file && s.entries.length > 0);
  const queue: Array<{ slot: SlotFileState; entry: TarEntryInfo }> = [];

  for (const slot of activeSlots) {
    for (const entry of slot.entries) {
      queue.push({ slot, entry });
    }
  }

  if (queue.length === 0) {
    throw new Error('هیچ فایلی برای فلش انتخاب نشده است.');
  }

  const totalBytes = queue.reduce((acc, item) => acc + item.entry.size, 0);
  const startTime = performance.now();
  let bytesSent = 0;

  callbacks.onLog(
    'protocol',
    `[آزمایشی] اعلام حجم کل به Loke: ${totalBytes.toLocaleString('en-US')} بایت · بسته ${options.chunkSizeKb} KB`
  );
  await new Promise((r) => setTimeout(r, 320));

  for (let i = 0; i < queue.length; i++) {
    if (abortSignal.aborted) {
      throw new Error('عملیات آزمایشی توسط کاربر متوقف شد.');
    }

    const { slot, entry } = queue[i];
    const pitMatch = matchFileToPit(entry.name, pit);
    const partitionLabel = pitMatch ? pitMatch.partitionName : entry.name;
    const partId = pitMatch ? pitMatch.partitionId : i + 1;

    callbacks.onLog(
      'info',
      `[آزمایشی] انتقال ${entry.name} ← ${partitionLabel} (ID: ${partId})`,
      `اسلات ${slot.slot}`
    );

    const steps = Math.max(4, Math.min(18, Math.ceil(entry.size / (256 * 1024))));
    const stepBytes = entry.size / steps;

    for (let step = 1; step <= steps; step++) {
      if (abortSignal.aborted) {
        throw new Error('عملیات آزمایشی توسط کاربر متوقف شد.');
      }
      await new Promise((r) => setTimeout(r, 75));
      const added = step === steps ? entry.size - stepBytes * (steps - 1) : stepBytes;
      bytesSent = Math.min(totalBytes, bytesSent + added);
      const elapsedMs = Math.max(1, performance.now() - startTime);
      const simulatedSpeed = Math.max((bytesSent / elapsedMs) * 1000, 42 * 1024 * 1024);

      callbacks.onProgress({
        phaseLabel: `در حال نوشتن پارتیشن ${partitionLabel}`,
        currentSlot: slot.slot,
        currentPartition: partitionLabel,
        currentFileName: entry.name,
        currentFileIndex: i + 1,
        totalFiles: queue.length,
        bytesSent: Math.round(bytesSent),
        totalBytes,
        speedBytesPerSec: simulatedSpeed,
        elapsedMs,
      });
    }

    callbacks.onLog('success', `[آزمایشی] پارتیشن ${partitionLabel} با موفقیت تایید شد.`);
  }

  callbacks.onLog(
    'protocol',
    options.autoReboot
      ? '[آزمایشی] پایان نشست 0x67 و ارسال دستور Auto Reboot.'
      : '[آزمایشی] پایان نشست 0x67 (دستگاه در حالت Download Mode باقی می‌ماند).'
  );
  await new Promise((r) => setTimeout(r, 250));
}
