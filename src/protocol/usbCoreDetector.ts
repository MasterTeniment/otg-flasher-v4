import {
  getWebUsbManager,
  OdinLogCallback,
  WebUSBDevice,
} from './odinWebUsb';
import { SAMSUNG_USB_VENDOR_ID } from './samsungUsbDriver';
import {
  ADB_INTERFACE_CLASS,
  ADB_INTERFACE_PROTOCOL,
  ADB_INTERFACE_SUBCLASS,
} from './adbWebUsb';
import {
  FASTBOOT_INTERFACE_CLASS,
  FASTBOOT_INTERFACE_PROTOCOL,
  FASTBOOT_INTERFACE_SUBCLASS,
} from './fastbootWebUsb';

export type DetectedUsbProtocol = 'odin' | 'adb' | 'fastboot' | 'mtp_only' | 'unknown';

export interface UsbCoreInspection {
  protocol: DetectedUsbProtocol;
  vendorName: string;
  summary: string;
  hasAdb: boolean;
  hasFastboot: boolean;
  hasOdinCdc: boolean;
  hasMtp: boolean;
}

const KNOWN_OEM_VENDORS: Record<number, string> = {
  0x04e8: 'Samsung',
  0x18d1: 'Google / Android',
  0x2717: 'Xiaomi / Poco / Redmi',
  0x2a70: 'OnePlus',
  0x22b8: 'Motorola',
  0x0fce: 'Sony',
  0x12d1: 'Huawei / Honor',
  0x22d9: 'Oppo / Realme',
  0x2d95: 'Vivo',
  0x0b05: 'ASUS',
  0x1004: 'LG',
  0x2e17: 'Nothing / CMF',
  0x2b0e: 'Nothing',
  0x0bb4: 'HTC',
  0x19d2: 'ZTE / Nubia / RedMagic',
  0x17ef: 'Lenovo / Motorola',
  0x0489: 'Nokia / Foxconn HMD',
  0x2e04: 'HMD Global / Nokia',
  0x3377: 'Infinix / Tecno / itel (Transsion)',
  0x2ae5: 'Fairphone',
  0x2a45: 'Meizu',
  0x1bbb: 'TCL / Alcatel',
  0x05c6: 'Qualcomm',
  0x0e8d: 'MediaTek',
  0x1782: 'Unisoc / Spreadtrum',
};

const SAMSUNG_DOWNLOAD_PIDS = new Set([0x685d, 0x6601, 0x68c3, 0x68a9]);

export function getVendorDisplayName(vendorId: number): string {
  return KNOWN_OEM_VENDORS[vendorId] || `USB Vendor 0x${vendorId.toString(16).toUpperCase()}`;
}

/**
 * Unified Android USB Filter injected into the core connection flow:
 * simultaneously discovers Samsung Odin, Android ADB, Android Fastboot, and major Android OEMs.
 */
export function getUnifiedAndroidUsbFilters(): Array<{
  vendorId?: number;
  classCode?: number;
  subclassCode?: number;
  protocolCode?: number;
}> {
  return [
    // Exact ADB interface (every Android brand with USB Debugging)
    {
      classCode: ADB_INTERFACE_CLASS,
      subclassCode: ADB_INTERFACE_SUBCLASS,
      protocolCode: ADB_INTERFACE_PROTOCOL,
    },
    // Exact Fastboot interface (every Android brand in Bootloader/Fastboot)
    {
      classCode: FASTBOOT_INTERFACE_CLASS,
      subclassCode: FASTBOOT_INTERFACE_SUBCLASS,
      protocolCode: FASTBOOT_INTERFACE_PROTOCOL,
    },
    // Samsung Odin / CDC-ACM Download Mode
    { vendorId: SAMSUNG_USB_VENDOR_ID },
    { classCode: 0x02 },
    { classCode: 0x0a },
    // Major Android OEMs (for composite/vendor-specific bootloaders)
    { vendorId: 0x18d1 }, // Google
    { vendorId: 0x2717 }, // Xiaomi
    { vendorId: 0x2a70 }, // OnePlus
    { vendorId: 0x22b8 }, // Motorola
    { vendorId: 0x0fce }, // Sony
    { vendorId: 0x12d1 }, // Huawei / Honor
    { vendorId: 0x22d9 }, // Oppo / Realme / OnePlus
    { vendorId: 0x2d95 }, // Vivo / iQOO
    { vendorId: 0x0b05 }, // ASUS / ROG
    { vendorId: 0x1004 }, // LG
    { vendorId: 0x2e17 }, // Nothing / CMF
    { vendorId: 0x2b0e }, // Nothing
    { vendorId: 0x0bb4 }, // HTC
    { vendorId: 0x19d2 }, // ZTE / Nubia / RedMagic
    { vendorId: 0x17ef }, // Lenovo
    { vendorId: 0x0489 }, // Nokia / Foxconn
    { vendorId: 0x2e04 }, // HMD Global / Nokia
    { vendorId: 0x3377 }, // Infinix / Tecno / itel (Transsion)
    { vendorId: 0x2ae5 }, // Fairphone
    { vendorId: 0x2a45 }, // Meizu
    { vendorId: 0x05c6 }, // Qualcomm
    { vendorId: 0x0e8d }, // MediaTek
    { vendorId: 0x1782 }, // Unisoc / Spreadtrum
  ];
}

export async function requestCoreAndroidUsbDevice(unfiltered = false): Promise<WebUSBDevice> {
  const usb = getWebUsbManager();
  if (!usb) {
    throw new Error(
      'مرورگر شما از WebUSB پشتیبانی نمی‌کند. لطفاً این اپلیکیشن را در Google Chrome (اندروید یا دسکتاپ) باز کنید.'
    );
  }

  const filters = unfiltered ? [] : getUnifiedAndroidUsbFilters();

  try {
    return await usb.requestDevice({
      filters: filters as Array<{ vendorId?: number; productId?: number; classCode?: number }>,
    });
  } catch (err) {
    const error = err as DOMException & { message?: string };
    if (error.name === 'NotFoundError') {
      throw new Error(
        'هیچ دستگاهی در پنجره USB انتخاب نشد یا دیده نشد. چک کنید: ۱) OTG گوشی میزبان روشن باشد؛ ۲) کابل دیتادار باشد؛ ۳) گوشی مقصد در Download Mode، Fastboot یا با USB Debugging روشن باشد؛ ۴) دکمه «اسکن بدون فیلتر» را امتحان کنید.'
      );
    }
    if (error.name === 'SecurityError') {
      throw new Error(
        'دسترسی WebUSB در این پنجره (iframe) مسدود است. لینک مستقیم اپ را در تب جدید Google Chrome باز کنید.'
      );
    }
    throw new Error(error.message || 'خطا در انتخاب دستگاه USB.');
  }
}

/**
 * Core auto-protocol inspector: reads USB descriptors on the selected phone and automatically
 * determines whether it is speaking Samsung Odin/Download, Android Fastboot, or Android ADB.
 */
export async function inspectUsbCoreProtocol(
  device: WebUSBDevice,
  onLog: OdinLogCallback
): Promise<UsbCoreInspection> {
  const vendorName = getVendorDisplayName(device.vendorId);

  if (!device.opened) {
    await device.open();
  }
  if (device.configuration === null && device.configurations.length > 0) {
    try {
      await device.selectConfiguration(device.configurations[0].configurationValue);
    } catch {
      // Android host may keep active config locked
    }
  }

  const config = device.configuration ?? device.configurations[0];
  let hasAdb = false;
  let hasFastboot = false;
  let hasOdinCdc = false;
  let hasMtp = false;

  if (config) {
    for (const iface of config.interfaces) {
      for (const alt of iface.alternates) {
        if (
          alt.interfaceClass === ADB_INTERFACE_CLASS &&
          alt.interfaceSubclass === ADB_INTERFACE_SUBCLASS &&
          alt.interfaceProtocol === ADB_INTERFACE_PROTOCOL
        ) {
          hasAdb = true;
        }
        if (
          alt.interfaceClass === FASTBOOT_INTERFACE_CLASS &&
          alt.interfaceSubclass === FASTBOOT_INTERFACE_SUBCLASS &&
          alt.interfaceProtocol === FASTBOOT_INTERFACE_PROTOCOL
        ) {
          hasFastboot = true;
        }
        if (alt.interfaceClass === 0x0a || alt.interfaceClass === 0x02) {
          hasOdinCdc = true;
        }
        if (alt.interfaceClass === 0x06 || alt.interfaceClass === 0x08) {
          hasMtp = true;
        }
      }
    }
  }

  const isSamsung = device.vendorId === SAMSUNG_USB_VENDOR_ID;
  const isSamsungDownloadPid = isSamsung && SAMSUNG_DOWNLOAD_PIDS.has(device.productId);

  // Resolution order:
  // 1. Explicit Fastboot interface -> Fastboot
  // 2. Samsung Download Mode PID (or Samsung CDC without MTP/ADB) -> Odin
  // 3. Explicit ADB interface (including running Samsung phones with USB Debugging!) -> ADB
  // 4. Samsung CDC fallback -> Odin
  // 5. MTP/Mass Storage only -> mtp_only (cable works, wrong phone mode!)
  let protocol: DetectedUsbProtocol = 'unknown';
  let summary = '';

  if (hasFastboot) {
    protocol = 'fastboot';
    summary = `حالت Fastboot شناسایی شد (${vendorName})`;
  } else if (isSamsungDownloadPid || (isSamsung && hasOdinCdc && !hasAdb && !hasMtp)) {
    protocol = 'odin';
    summary = `حالت Samsung Download Mode (Odin) شناسایی شد`;
  } else if (hasAdb) {
    protocol = 'adb';
    summary = `حالت Android ADB (USB Debugging) شناسایی شد (${vendorName})`;
  } else if (isSamsung && hasOdinCdc) {
    protocol = 'odin';
    summary = `کانال Samsung CDC-ACM شناسایی شد`;
  } else if (hasMtp) {
    protocol = 'mtp_only';
    summary = `گوشی ${vendorName} روی کابل OTG شناسایی شد اما فقط در حالت انتقال فایل (MTP) است`;
  } else {
    protocol = 'unknown';
    summary = `دستگاه ${vendorName} روی USB دیده شد اما کانال Odin/ADB/Fastboot فعال نبود`;
  }

  onLog(
    'protocol',
    `تشخیص خودکار هسته USB: ${summary}`,
    `ADB=${hasAdb ? 'بله' : 'خیر'} · Fastboot=${hasFastboot ? 'بله' : 'خیر'} · Odin/CDC=${hasOdinCdc ? 'بله' : 'خیر'} · MTP=${hasMtp ? 'بله' : 'خیر'}`
  );

  return {
    protocol,
    vendorName,
    summary,
    hasAdb,
    hasFastboot,
    hasOdinCdc,
    hasMtp,
  };
}
