import { OdinLogCallback, WebUSBDevice } from './odinWebUsb';

export interface SamsungUsbPidProfile {
  vendorId: number;
  productId: number;
  code: string;
  nameFa: string;
  mode: 'download' | 'composite' | 'legacy' | 'mtp_normal';
}

export const SAMSUNG_USB_VENDOR_ID = 0x04e8;

/**
 * Built-in User-Space Samsung USB CDC-ACM / Odin Driver Device Registry.
 */
export const SAMSUNG_USB_DRIVER_PROFILES: SamsungUsbPidProfile[] = [
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x685d,
    code: 'SAM_ODIN_MAIN',
    nameFa: 'Samsung Download Mode (Odin / Loke اصلی)',
    mode: 'download',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x68c3,
    code: 'SAM_ODIN_COMP',
    nameFa: 'Samsung Composite Modem + Odin',
    mode: 'composite',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x6601,
    code: 'SAM_ODIN_LEG',
    nameFa: 'Samsung Download Mode (مدل‌های کلاسیک)',
    mode: 'legacy',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x685e,
    code: 'SAM_CDC_MODEM',
    nameFa: 'Samsung Mobile USB CDC Modem',
    mode: 'composite',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x6860,
    code: 'SAM_MTP_ACM',
    nameFa: 'Samsung MTP + ACM (حالت روشن/معمولی یا Composite)',
    mode: 'mtp_normal',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x6863,
    code: 'SAM_RNDIS_ACM',
    nameFa: 'Samsung Composite RNDIS + ACM',
    mode: 'composite',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x6864,
    code: 'SAM_RNDIS_ADB',
    nameFa: 'Samsung Composite RNDIS + DM + Modem',
    mode: 'composite',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x6866,
    code: 'SAM_PTP_ACM',
    nameFa: 'Samsung Composite PTP + ACM',
    mode: 'composite',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x68a9,
    code: 'SAM_EXYNOS_DL',
    nameFa: 'Samsung Exynos / Bootloader Interface',
    mode: 'download',
  },
  {
    vendorId: SAMSUNG_USB_VENDOR_ID,
    productId: 0x685b,
    code: 'SAM_MASS_ACM',
    nameFa: 'Samsung Mass Storage + CDC ACM',
    mode: 'legacy',
  },
];

// USB CDC-ACM Class-Specific Requests (equivalent to Samsung ssudmdm / Linux cdc_acm driver)
const USB_CDC_SET_LINE_CODING = 0x20;
const USB_CDC_SET_CONTROL_LINE_STATE = 0x22;
const CDC_CONTROL_DTR_RTS = 0x0003; // DTR (bit 0) + RTS (bit 1)

export interface SamsungDriverBinding {
  driverVersion: string;
  profileName: string;
  controlInterfaceNumber: number | null;
  dataInterfaceNumber: number;
  epIn: number;
  epOut: number;
  epInPacketSize: number;
  lineCodingLabel: string;
  dtrRtsAsserted: boolean;
}

export interface UsbDeviceDiagnosis {
  isSamsung: boolean;
  isLikelyDownloadMode: boolean;
  warningMessage: string | null;
}

export function lookupSamsungProfile(vendorId: number, productId: number): SamsungUsbPidProfile | null {
  return (
    SAMSUNG_USB_DRIVER_PROFILES.find(
      (p) => p.vendorId === vendorId && p.productId === productId
    ) ?? null
  );
}

/**
 * Broad Samsung USB filter: matches ANY Samsung USB PID under VID 0x04E8
 * plus standard CDC Communication/Data interfaces so newer Galaxy models are never hidden.
 */
export function getSamsungUsbFilters(): Array<{ vendorId?: number; classCode?: number }> {
  return [
    { vendorId: SAMSUNG_USB_VENDOR_ID },
    { classCode: 0x02 }, // CDC Communication
    { classCode: 0x0a }, // CDC Data
  ];
}

/**
 * Diagnoses what mode the selected USB device is actually in (Download Mode vs MTP/Normal vs non-Samsung).
 */
export function diagnoseUsbDeviceMode(device: WebUSBDevice): UsbDeviceDiagnosis {
  const vid = device.vendorId;
  const pid = device.productId;

  if (vid !== SAMSUNG_USB_VENDOR_ID) {
    if (vid === 0x0e8d) {
      return {
        isSamsung: false,
        isLikelyDownloadMode: false,
        warningMessage:
          'دستگاه متصل‌شده با چیپ MediaTek (VID 0x0E8D) شناسایی شد. پروتکل Odin مخصوص گوشی‌های سامسونگ در حالت Download Mode است.',
      };
    }
    if (vid === 0x05c6) {
      return {
        isSamsung: false,
        isLikelyDownloadMode: false,
        warningMessage:
          'دستگاه متصل‌شده در حالت Qualcomm EDL/9008 (VID 0x05C6) است، نه حالت Download Mode سامسونگ.',
      };
    }
    if (vid === 0x18d1 || vid === 0x2717 || vid === 0x12d1) {
      return {
        isSamsung: false,
        isLikelyDownloadMode: false,
        warningMessage:
          `دستگاه انتخاب‌شده برند سامسونگ نیست (VID 0x${vid.toString(16).toUpperCase()}). پروتکل Odin فقط روی گوشی‌های سامسونگ کار می‌کند.`,
      };
    }
    return {
      isSamsung: false,
      isLikelyDownloadMode: false,
      warningMessage:
        `شناسه سازنده این دستگاه سامسونگ نیست (VID 0x${vid.toString(16).toUpperCase()} : PID 0x${pid.toString(16).toUpperCase()}).`,
    };
  }

  // Samsung device connected — check if it's in normal MTP/Android mode instead of Download Mode
  if (pid === 0x6860 || pid === 0x6865 || pid === 0x6861) {
    return {
      isSamsung: true,
      isLikelyDownloadMode: false,
      warningMessage:
        `گوشی سامسونگ شما شناسایی شد (PID 0x${pid.toString(16).toUpperCase()}) اما در حالت عادی/انتقال فایل (MTP) است، نه Download Mode! گوشی مقصد را خاموش کنید، ولوم بالا + پایین را نگه دارید، کابل را وصل کنید و سپس یک‌بار ولوم بالا را بزنید تا عبارت «Downloading...» نمایش داده شود.`,
    };
  }

  return {
    isSamsung: true,
    isLikelyDownloadMode: true,
    warningMessage: null,
  };
}

function buildCdcLineCodingPacket(baudRate = 115200): Uint8Array {
  const buf = new Uint8Array(7);
  const view = new DataView(buf.buffer);
  view.setUint32(0, baudRate, true);
  buf[4] = 0x00; // 1 Stop bit
  buf[5] = 0x00; // None Parity
  buf[6] = 0x08; // 8 Data bits
  return buf;
}

function withTimeout<T>(promise: Promise<T>, ms: number, label: string): Promise<T> {
  return new Promise<T>((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error(label)), ms);
    promise.then(
      (val) => {
        clearTimeout(timer);
        resolve(val);
      },
      (err) => {
        clearTimeout(timer);
        reject(err);
      }
    );
  });
}

/**
 * Binds our built-in User-Space Samsung CDC-ACM USB Driver to the opened WebUSBDevice.
 */
export async function bindSamsungUsbDriver(
  device: WebUSBDevice,
  onLog: OdinLogCallback
): Promise<SamsungDriverBinding> {
  const profile = lookupSamsungProfile(device.vendorId, device.productId);
  const profileName = profile
    ? profile.nameFa
    : `Samsung USB (VID 0x${device.vendorId.toString(16).toUpperCase()} : PID 0x${device.productId.toString(16).toUpperCase()})`;

  onLog(
    'protocol',
    `بارگذاری درایور داخلی Samsung CDC-ACM WebUSB v1.5...`,
    `پروفایل: ${profileName}`
  );

  const diag = diagnoseUsbDeviceMode(device);
  if (diag.warningMessage) {
    onLog('warn', diag.warningMessage);
  }

  if (!device.opened) {
    await device.open();
  }

  if (device.configuration === null && device.configurations.length > 0) {
    try {
      await device.selectConfiguration(device.configurations[0].configurationValue);
    } catch {
      // Some Android hosts keep configuration active automatically
    }
  }

  const config = device.configuration ?? device.configurations[0];
  if (!config) {
    throw new Error('پیکربندی USB روی دستگاه مقصد فعال نشد.');
  }

  // Log discovered USB interfaces for exact troubleshooting
  const ifaceSummary = config.interfaces
    .map((i) => {
      const alt = i.alternates[0];
      const cls = alt ? `0x${alt.interfaceClass.toString(16).padStart(2, '0')}` : '??';
      const eps = alt
        ? alt.endpoints.map((e) => `${e.direction}:${e.type}#${e.endpointNumber}(${e.packetSize}B)`).join(',')
        : '';
      return `#${i.interfaceNumber}(cls=${cls}${eps ? ` [${eps}]` : ''})`;
    })
    .join(' · ');
  onLog('protocol', `اینترفیس‌های USB کشف‌شده: ${ifaceSummary || 'خالی'}`);

  let controlIfaceNum: number | null = null;
  let dataIfaceNum = -1;
  let dataAltSetting = 0;
  let epIn = -1;
  let epOut = -1;
  let epInPacketSize = 512;

  for (const iface of config.interfaces) {
    for (const alt of iface.alternates) {
      if (alt.interfaceClass === 0x02 && controlIfaceNum === null) {
        controlIfaceNum = iface.interfaceNumber;
      }
      const bulkIn = alt.endpoints.find((e) => e.direction === 'in' && e.type === 'bulk');
      const bulkOut = alt.endpoints.find((e) => e.direction === 'out' && e.type === 'bulk');
      if (alt.interfaceClass === 0x0a && bulkIn && bulkOut && dataIfaceNum === -1) {
        dataIfaceNum = iface.interfaceNumber;
        dataAltSetting = alt.alternateSetting;
        epIn = bulkIn.endpointNumber;
        epOut = bulkOut.endpointNumber;
        epInPacketSize = bulkIn.packetSize || 512;
      }
    }
  }

  // Fallback: vendor-specific (0xFF) or any interface exposing Bulk IN + Bulk OUT
  if (dataIfaceNum === -1) {
    for (const iface of config.interfaces) {
      for (const alt of iface.alternates) {
        const bulkIn = alt.endpoints.find((e) => e.direction === 'in' && e.type === 'bulk');
        const bulkOut = alt.endpoints.find((e) => e.direction === 'out' && e.type === 'bulk');
        if (bulkIn && bulkOut) {
          dataIfaceNum = iface.interfaceNumber;
          dataAltSetting = alt.alternateSetting;
          epIn = bulkIn.endpointNumber;
          epOut = bulkOut.endpointNumber;
          epInPacketSize = bulkIn.packetSize || 512;
          break;
        }
      }
      if (dataIfaceNum !== -1) break;
    }
  }

  if (dataIfaceNum === -1) {
    throw new Error(
      diag.warningMessage ||
        'کانال انتقال Bulk USB (پروتکل Odin CDC-Data) روی دستگاه یافت نشد. مطمئن شوید گوشی مقصد روی صفحه آبی «Downloading...» قرار دارد (پس از صفحه هشدار، یک‌بار ولوم بالا را بزنید).'
    );
  }

  // Claim CDC Control interface (best-effort with 1.5s timeout so it never hangs)
  let dtrRtsAsserted = false;
  if (controlIfaceNum !== null) {
    try {
      await device.claimInterface(controlIfaceNum);
      if (typeof device.controlTransferOut === 'function') {
        await withTimeout(
          device.controlTransferOut(
            {
              requestType: 'class',
              recipient: 'interface',
              request: USB_CDC_SET_LINE_CODING,
              value: 0,
              index: controlIfaceNum,
            },
            buildCdcLineCodingPacket(115200)
          ),
          1500,
          'تایم‌اوت تنظیم CDC Line Coding'
        );

        await withTimeout(
          device.controlTransferOut({
            requestType: 'class',
            recipient: 'interface',
            request: USB_CDC_SET_CONTROL_LINE_STATE,
            value: CDC_CONTROL_DTR_RTS,
            index: controlIfaceNum,
          }),
          1500,
          'تایم‌اوت تنظیم CDC DTR/RTS'
        );
        dtrRtsAsserted = true;
        onLog(
          'protocol',
          `کانال کنترلی CDC-ACM #${controlIfaceNum} مقداردهی شد (115200 8N1 · DTR+RTS فعال).`
        );
      }
    } catch {
      onLog(
        'info',
        `کانال کنترلی CDC #${controlIfaceNum} لازم نبود؛ ادامه مستقیم با کانال داده Bulk.`
      );
      controlIfaceNum = null;
    }
  }

  // Claim CDC Data interface (required for Odin Bulk Transfers)
  try {
    await device.claimInterface(dataIfaceNum);
    if (dataAltSetting !== 0 && typeof device.selectAlternateInterface === 'function') {
      await device.selectAlternateInterface(dataIfaceNum, dataAltSetting);
    }
  } catch {
    throw new Error(
      diag.warningMessage ||
        `پورت USB #${dataIfaceNum} توسط سیستم‌عامل یا برنامه دیگری اشغال شده است. در اندروید پنجره مدیریت فایل OTG را ببندید و کابل را جدا و دوباره وصل کنید؛ در ویندوز با Zadig درایور WinUSB را روی دستگاه تنظیم کنید.`
    );
  }

  // Clear any stale USB halt conditions on Bulk IN/OUT
  if (typeof device.clearHalt === 'function') {
    try {
      await device.clearHalt('in', epIn);
      await device.clearHalt('out', epOut);
    } catch {
      // Non-fatal
    }
  }

  onLog(
    'success',
    `درایور Samsung CDC-ACM متصل شد (Data #${dataIfaceNum} · OUT 0x${epOut.toString(16)} / IN 0x${epIn.toString(16)} · ${epInPacketSize}B).`
  );

  return {
    driverVersion: 'Samsung User-Space CDC-ACM v1.5',
    profileName,
    controlInterfaceNumber: controlIfaceNum,
    dataInterfaceNumber: dataIfaceNum,
    epIn,
    epOut,
    epInPacketSize,
    lineCodingLabel: '115200 8N1',
    dtrRtsAsserted,
  };
}
