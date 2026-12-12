import {
  getWebUsbManager,
  OdinLogCallback,
  WebUSBDevice,
  WebUSBInTransferResult,
} from './odinWebUsb';

export const FASTBOOT_INTERFACE_CLASS = 0xff;
export const FASTBOOT_INTERFACE_SUBCLASS = 0x42;
export const FASTBOOT_INTERFACE_PROTOCOL = 0x03;

export interface FastbootResponse {
  status: 'OKAY' | 'FAIL' | 'DATA';
  message: string;
  infoLines: string[];
  dataSize?: number;
}

export interface FastbootDeviceInfo {
  product: string;
  variant: string;
  serialNo: string;
  bootloaderVersion: string;
  currentSlot: string;
  unlocked: string;
  maxDownloadSize: number;
  rawVars: Record<string, string>;
}

export interface FastbootFlashProgress {
  phase: 'downloading' | 'flashing' | 'done';
  bytesSent: number;
  totalBytes: number;
  speedBytesPerSec: number;
  percent: number;
}

export async function requestFastbootUsbDevice(unfiltered = false): Promise<WebUSBDevice> {
  const usb = getWebUsbManager();
  if (!usb) {
    throw new Error(
      'مرورگر شما از WebUSB پشتیبانی نمی‌کند. لطفاً در Google Chrome (اندروید یا دسکتاپ) باز کنید.'
    );
  }

  const filters = unfiltered
    ? []
    : [
        {
          classCode: FASTBOOT_INTERFACE_CLASS,
          subclassCode: FASTBOOT_INTERFACE_SUBCLASS,
          protocolCode: FASTBOOT_INTERFACE_PROTOCOL,
        },
        // Common Fastboot Vendor IDs across all major Android OEMs
        { vendorId: 0x18d1 }, // Google Pixel
        { vendorId: 0x2717 }, // Xiaomi / Redmi / POCO
        { vendorId: 0x2a70 }, // OnePlus
        { vendorId: 0x22b8 }, // Motorola
        { vendorId: 0x0fce }, // Sony Xperia
        { vendorId: 0x12d1 }, // Huawei / Honor
        { vendorId: 0x22d9 }, // OPPO / Realme
        { vendorId: 0x2d95 }, // Vivo / iQOO
        { vendorId: 0x0b05 }, // ASUS / ROG
        { vendorId: 0x1004 }, // LG
        { vendorId: 0x0bb4 }, // HTC
        { vendorId: 0x19d2 }, // ZTE / Nubia / RedMagic
        { vendorId: 0x2b0e }, // Nothing
        { vendorId: 0x2e17 }, // Nothing / CMF
        { vendorId: 0x0489 }, // Nokia / Foxconn
        { vendorId: 0x2e04 }, // HMD Global
        { vendorId: 0x3377 }, // Infinix / Tecno / itel
        { vendorId: 0x05c6 }, // Qualcomm
        { vendorId: 0x0e8d }, // MediaTek
      ];

  try {
    return await usb.requestDevice({ filters: filters as Array<{ vendorId?: number; productId?: number; classCode?: number }> });
  } catch (err) {
    const error = err as DOMException & { message?: string };
    if (error.name === 'NotFoundError') {
      throw new Error(
        'دستگاه Fastboot انتخاب نشد یا پیدا نشد. مطمئن شوید گوشی مقصد روی صفحه FASTBOOT است، OTG گوشی میزبان روشن است، یا «اسکن بدون فیلتر» را امتحان کنید.'
      );
    }
    if (error.name === 'SecurityError') {
      throw new Error(
        'دسترسی WebUSB در iframe مسدود است. صفحه را مستقیم در تب مستقل Google Chrome باز کنید.'
      );
    }
    throw new Error(error.message || 'خطا در انتخاب دستگاه Fastboot.');
  }
}

export class FastbootWebUsbSession {
  private device: WebUSBDevice;
  private interfaceNumber = -1;
  private epIn = -1;
  private epOut = -1;
  private epInPacketSize = 512;
  private maxDownloadSize = 256 * 1024 * 1024; // 256MB default fallback

  constructor(device: WebUSBDevice) {
    this.device = device;
  }

  public getUsbDevice(): WebUSBDevice {
    return this.device;
  }

  public async connect(onLog: OdinLogCallback): Promise<{
    interfaceNumber: number;
    epIn: number;
    epOut: number;
  }> {
    onLog('protocol', 'در حال باز کردن دستگاه USB و جستجوی اینترفیس Fastboot (0xFF/0x42/0x03)...');
    if (!this.device.opened) {
      await this.device.open();
    }

    if (this.device.configuration === null && this.device.configurations.length > 0) {
      try {
        await this.device.selectConfiguration(this.device.configurations[0].configurationValue);
      } catch {
        // Android host may already hold configuration active
      }
    }

    const config = this.device.configuration ?? this.device.configurations[0];
    if (!config) {
      throw new Error('پیکربندی USB روی دستگاه Fastboot یافت نشد.');
    }

    let foundIface = -1;
    let foundAlt = 0;
    let foundIn = -1;
    let foundOut = -1;
    let foundInSize = 512;

    // Priority 1: Exact Fastboot interface signature (class 0xFF, subclass 0x42, protocol 0x03)
    for (const iface of config.interfaces) {
      for (const alt of iface.alternates) {
        if (
          alt.interfaceClass === FASTBOOT_INTERFACE_CLASS &&
          alt.interfaceSubclass === FASTBOOT_INTERFACE_SUBCLASS &&
          alt.interfaceProtocol === FASTBOOT_INTERFACE_PROTOCOL
        ) {
          const bIn = alt.endpoints.find((e) => e.direction === 'in' && e.type === 'bulk');
          const bOut = alt.endpoints.find((e) => e.direction === 'out' && e.type === 'bulk');
          if (bIn && bOut) {
            foundIface = iface.interfaceNumber;
            foundAlt = alt.alternateSetting;
            foundIn = bIn.endpointNumber;
            foundOut = bOut.endpointNumber;
            foundInSize = bIn.packetSize || 512;
            break;
          }
        }
      }
      if (foundIface !== -1) break;
    }

    if (foundIface === -1) {
      throw new Error(
        'اینترفیس استاندارد Fastboot (0xFF/0x42/0x03) روی این دستگاه یافت نشد. مطمئن شوید گوشی مقصد در حالت Fastboot / Bootloader است.'
      );
    }

    await this.device.claimInterface(foundIface);
    if (foundAlt !== 0 && typeof this.device.selectAlternateInterface === 'function') {
      await this.device.selectAlternateInterface(foundIface, foundAlt);
    }

    this.interfaceNumber = foundIface;
    this.epIn = foundIn;
    this.epOut = foundOut;
    this.epInPacketSize = foundInSize;

    if (typeof this.device.clearHalt === 'function') {
      try {
        await this.device.clearHalt('in', this.epIn);
        await this.device.clearHalt('out', this.epOut);
      } catch {
        // Non-fatal
      }
    }

    onLog(
      'success',
      `درایور داخلی Fastboot WebUSB متصل شد (Interface #${foundIface} · OUT 0x${foundOut.toString(16)} / IN 0x${foundIn.toString(16)}).`
    );

    return { interfaceNumber: foundIface, epIn: foundIn, epOut: foundOut };
  }

  private async readPacket(timeoutMs = 15000): Promise<string> {
    const reqLen = Math.max(64, this.epInPacketSize || 512);
    const res = await new Promise<WebUSBInTransferResult>((resolve, reject) => {
      const timer = setTimeout(
        () => reject(new Error('زمان انتظار پاسخ Fastboot به پایان رسید (Timeout).')),
        timeoutMs
      );
      this.device.transferIn(this.epIn, reqLen).then(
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
      throw new Error(`خطای دریافت پاسخ Fastboot (وضعیت USB: ${res.status})`);
    }
    const bytes = new Uint8Array(res.data.buffer, res.data.byteOffset, res.data.byteLength);
    return new TextDecoder('ascii').decode(bytes).replace(/\0+$/, '');
  }

  public async sendCommand(command: string, timeoutMs = 15000): Promise<FastbootResponse> {
    const encoded = new TextEncoder().encode(command);
    const outRes = await this.device.transferOut(this.epOut, encoded);
    if (outRes.status !== 'ok') {
      throw new Error(`ارسال دستور Fastboot ناموفق بود (وضعیت: ${outRes.status})`);
    }

    const infoLines: string[] = [];

    while (true) {
      const reply = await this.readPacket(timeoutMs);
      const prefix = reply.slice(0, 4);
      const body = reply.slice(4);

      if (prefix === 'INFO') {
        infoLines.push(body);
        continue;
      }
      if (prefix === 'OKAY') {
        return { status: 'OKAY', message: body, infoLines };
      }
      if (prefix === 'FAIL') {
        return { status: 'FAIL', message: body || 'دستور توسط بوت‌لودر رد شد.', infoLines };
      }
      if (prefix === 'DATA') {
        const dataSize = parseInt(body, 16);
        return { status: 'DATA', message: body, infoLines, dataSize };
      }
      throw new Error(`پاسخ ناشناخته از بوت‌لودر Fastboot: "${reply}"`);
    }
  }

  public async getDeviceInfo(onLog: OdinLogCallback): Promise<FastbootDeviceInfo> {
    const rawVars: Record<string, string> = {};
    const keys = [
      'product',
      'variant',
      'serialno',
      'version-bootloader',
      'current-slot',
      'unlocked',
      'max-download-size',
    ];

    for (const key of keys) {
      try {
        const res = await this.sendCommand(`getvar:${key}`, 4000);
        if (res.status === 'OKAY' && res.message.trim()) {
          rawVars[key] = res.message.trim();
        }
      } catch {
        // Variable not supported by this bootloader
      }
    }

    // Parse max-download-size (can be hex like "0x20000000" or decimal)
    const rawMax = rawVars['max-download-size'];
    if (rawMax) {
      const parsed = rawMax.startsWith('0x') ? parseInt(rawMax, 16) : parseInt(rawMax, 10);
      if (Number.isFinite(parsed) && parsed > 1024 * 1024) {
        this.maxDownloadSize = parsed;
      }
    }

    const info: FastbootDeviceInfo = {
      product: rawVars['product'] || 'نامشخص',
      variant: rawVars['variant'] || '—',
      serialNo: rawVars['serialno'] || this.device.serialNumber || '—',
      bootloaderVersion: rawVars['version-bootloader'] || '—',
      currentSlot: rawVars['current-slot'] || 'تک‌اسلات (Non-A/B)',
      unlocked: rawVars['unlocked'] || 'نامشخص',
      maxDownloadSize: this.maxDownloadSize,
      rawVars,
    };

    onLog(
      'success',
      `اطلاعات Fastboot دریافت شد: ${info.product} · بوت‌لودر ${info.unlocked === 'yes' ? 'آنلاک' : info.unlocked}`
    );

    return info;
  }

  /**
   * Streams a local .img/.bin partition image directly via Fastboot download:<hex> + flash:<partition>.
   */
  public async flashPartition(
    partition: string,
    file: File,
    onLog: OdinLogCallback,
    onProgress: (p: FastbootFlashProgress) => void,
    abortSignal: AbortSignal
  ): Promise<void> {
    if (file.size <= 0) {
      throw new Error('فایل انتخاب‌شده خالی است.');
    }

    if (file.size > this.maxDownloadSize) {
      throw new Error(
        `حجم فایل (${Math.round(file.size / (1024 * 1024))} MB) از حداکثر بافر بوت‌لودر (${Math.round(this.maxDownloadSize / (1024 * 1024))} MB) بیشتر است. برای ایمیج‌های بسیار بزرگ باید فایل Sparse (.img) استفاده شود.`
      );
    }

    const hexSize = file.size.toString(16).padStart(8, '0');
    onLog('protocol', `ارسال فرمان download:${hexSize} برای پارتیشن ${partition}...`);

    const dlResp = await this.sendCommand(`download:${hexSize}`, 15000);
    if (dlResp.status !== 'DATA') {
      throw new Error(`بوت‌لودر درخواست download را رد کرد: ${dlResp.message}`);
    }

    const chunkSize = 512 * 1024; // 512KB streaming chunks for Android OTG stability
    const startTime = performance.now();
    let offset = 0;

    while (offset < file.size) {
      if (abortSignal.aborted) {
        throw new Error('عملیات فلش Fastboot توسط کاربر متوقف شد.');
      }
      const sliceLen = Math.min(chunkSize, file.size - offset);
      const buf = await file.slice(offset, offset + sliceLen).arrayBuffer();
      const res = await this.device.transferOut(this.epOut, buf);
      if (res.status !== 'ok') {
        throw new Error(`خطای انتقال USB حین ارسال داده Fastboot (${res.status})`);
      }
      offset += sliceLen;
      const elapsedMs = Math.max(1, performance.now() - startTime);
      onProgress({
        phase: 'downloading',
        bytesSent: offset,
        totalBytes: file.size,
        speedBytesPerSec: (offset / elapsedMs) * 1000,
        percent: (offset / file.size) * 90,
      });
    }

    // Read OKAY after download completes
    const dlDone = await this.readPacket(30000);
    if (!dlDone.startsWith('OKAY')) {
      throw new Error(`بوت‌لودر دریافت داده را تایید نکرد: ${dlDone}`);
    }

    onLog('info', `داده با موفقیت به رم گوشی منتقل شد. در حال نوشتن روی پارتیشن ${partition}...`);
    onProgress({
      phase: 'flashing',
      bytesSent: file.size,
      totalBytes: file.size,
      speedBytesPerSec: 0,
      percent: 94,
    });

    const flashResp = await this.sendCommand(`flash:${partition}`, 120000);
    flashResp.infoLines.forEach((line) => onLog('protocol', `INFO: ${line}`));
    if (flashResp.status !== 'OKAY') {
      throw new Error(`خطای نوشتن پارتیشن ${partition}: ${flashResp.message}`);
    }

    onProgress({
      phase: 'done',
      bytesSent: file.size,
      totalBytes: file.size,
      speedBytesPerSec: 0,
      percent: 100,
    });
    onLog('success', `پارتیشن ${partition} با موفقیت فلش شد (OKAY).`);
  }

  public async disconnect(onLog: OdinLogCallback): Promise<void> {
    try {
      if (this.interfaceNumber >= 0 && this.device.opened) {
        await this.device.releaseInterface(this.interfaceNumber);
      }
      if (this.device.opened) {
        await this.device.close();
      }
      onLog('info', 'ارتباط Fastboot USB بسته شد.');
    } catch {
      // Device likely rebooted
    }
  }
}
