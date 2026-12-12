import {
  getWebUsbManager,
  OdinLogCallback,
  WebUSBDevice,
  WebUSBInTransferResult,
} from './odinWebUsb';

export const ADB_INTERFACE_CLASS = 0xff;
export const ADB_INTERFACE_SUBCLASS = 0x42;
export const ADB_INTERFACE_PROTOCOL = 0x01;

// ADB Wire Protocol Commands (little-endian ASCII)
const A_CNXN = 0x4e584e43; // "CNXN"
const A_AUTH = 0x48545541; // "AUTH"
const A_OPEN = 0x4e45504f; // "OPEN"
const A_OKAY = 0x59414b4f; // "OKAY"
const A_CLSE = 0x45534c43; // "CLSE"
const A_WRTE = 0x45545257; // "WRTE"

const ADB_AUTH_TOKEN = 1;
const ADB_AUTH_SIGNATURE = 2;
const ADB_AUTH_RSAPUBLICKEY = 3;

const ADB_PROTOCOL_VERSION = 0x01000001;
const ADB_MAX_DATA = 256 * 1024;
const ADB_KEY_STORAGE = 'flashodin_adb_rsa_jwk_v1';

interface AdbPacket {
  command: number;
  arg0: number;
  arg1: number;
  payload: Uint8Array;
}

export interface AdbDeviceSummary {
  banner: string;
  model: string;
  deviceCodename: string;
  product: string;
  androidVersion: string;
  sdkVersion: string;
  batteryLevel: string;
}

interface StoredRsaKey {
  n: string;
  e: string;
  d: string;
}

function base64UrlToBigInt(b64u: string): bigint {
  const b64 = b64u.replace(/-/g, '+').replace(/_/g, '/');
  const pad = b64.length % 4 === 0 ? '' : '='.repeat(4 - (b64.length % 4));
  const raw = atob(b64 + pad);
  let hex = '';
  for (let i = 0; i < raw.length; i++) {
    hex += raw.charCodeAt(i).toString(16).padStart(2, '0');
  }
  return BigInt('0x' + (hex || '0'));
}

function modPow(base: bigint, exp: bigint, mod: bigint): bigint {
  let result = 1n;
  let b = base % mod;
  let e = exp;
  while (e > 0n) {
    if ((e & 1n) === 1n) {
      result = (result * b) % mod;
    }
    e >>= 1n;
    b = (b * b) % mod;
  }
  return result;
}

function modInverse32(n0: bigint): number {
  const mod = 1n << 32n;
  let inv = 1n;
  for (let i = 0; i < 5; i++) {
    inv = (inv * (2n - ((n0 * inv) % mod))) % mod;
    if (inv < 0n) inv += mod;
  }
  const negInv = (mod - inv) % mod;
  return Number(negInv);
}

/**
 * Generates or loads a persistent RSA-2048 keypair in localStorage for ADB authentication.
 */
async function getOrCreateAdbRsaKey(): Promise<StoredRsaKey> {
  try {
    const cached = localStorage.getItem(ADB_KEY_STORAGE);
    if (cached) {
      const parsed = JSON.parse(cached) as StoredRsaKey;
      if (parsed.n && parsed.d && parsed.e) return parsed;
    }
  } catch {
    // Regenerate if storage unavailable
  }

  const keyPair = await crypto.subtle.generateKey(
    {
      name: 'RSASSA-PKCS1-v1_5',
      modulusLength: 2048,
      publicExponent: new Uint8Array([0x01, 0x00, 0x01]),
      hash: 'SHA-1',
    },
    true,
    ['sign', 'verify']
  );

  const jwk = await crypto.subtle.exportKey('jwk', keyPair.privateKey);
  if (!jwk.n || !jwk.d || !jwk.e) {
    throw new Error('تولید کلید RSA-2048 برای احراز هویت ADB ناموفق بود.');
  }

  const stored: StoredRsaKey = { n: jwk.n, e: jwk.e, d: jwk.d };
  try {
    localStorage.setItem(ADB_KEY_STORAGE, JSON.stringify(stored));
  } catch {
    // Non-fatal
  }
  return stored;
}

/**
 * Encodes RSA-2048 public key into Android's exact 524-byte RSAPublicKey binary format
 * (length=64, n0inv, n[64] LE, rr[64] LE, exponent=65537), Base64 encoded + " flashodin@webusb\0".
 */
function buildAndroidAdbPublicKey(key: StoredRsaKey): Uint8Array {
  const n = base64UrlToBigInt(key.n);
  const e = base64UrlToBigInt(key.e);
  const words = 64; // 2048 bits / 32 bits
  const buf = new ArrayBuffer(4 + 4 + words * 4 + words * 4 + 4);
  const view = new DataView(buf);

  view.setUint32(0, words, true);
  const n0 = n & 0xffffffffn;
  view.setUint32(4, modInverse32(n0), true);

  // Little-endian modulus n
  let tmpN = n;
  for (let i = 0; i < words; i++) {
    view.setUint32(8 + i * 4, Number(tmpN & 0xffffffffn), true);
    tmpN >>= 32n;
  }

  // Montgomery R^2 mod n = (2^2048)^2 mod n = 2^4096 mod n
  const r = (1n << 2048n) % n;
  let rr = (r * r) % n;
  for (let i = 0; i < words; i++) {
    view.setUint32(8 + words * 4 + i * 4, Number(rr & 0xffffffffn), true);
    rr >>= 32n;
  }

  view.setUint32(8 + words * 8, Number(e), true);

  const bytes = new Uint8Array(buf);
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  const b64 = btoa(binary);
  return new TextEncoder().encode(`${b64} flashodin@webusb\0`);
}

/**
 * Signs a raw 20-byte ADB AUTH_TOKEN using exact PKCS#1 v1.5 SHA-1 DigestInfo + RSA-2048 private exponent.
 */
function signAdbAuthToken(token: Uint8Array, key: StoredRsaKey): Uint8Array {
  const n = base64UrlToBigInt(key.n);
  const d = base64UrlToBigInt(key.d);
  const keyBytes = 256; // 2048 bits

  // DER DigestInfo prefix for SHA-1 (15 bytes)
  const sha1Prefix = new Uint8Array([
    0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
    0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14,
  ]);

  const em = new Uint8Array(keyBytes);
  const tLen = sha1Prefix.length + token.length;
  const psLen = keyBytes - tLen - 3;

  em[0] = 0x00;
  em[1] = 0x01;
  for (let i = 0; i < psLen; i++) em[2 + i] = 0xff;
  em[2 + psLen] = 0x00;
  em.set(sha1Prefix, 3 + psLen);
  em.set(token, 3 + psLen + sha1Prefix.length);

  let m = 0n;
  for (let i = 0; i < em.length; i++) {
    m = (m << 8n) | BigInt(em[i]);
  }

  const s = modPow(m, d, n);
  const sig = new Uint8Array(keyBytes);
  let tmp = s;
  for (let i = keyBytes - 1; i >= 0; i--) {
    sig[i] = Number(tmp & 0xffn);
    tmp >>= 8n;
  }
  return sig;
}

function calcAdbChecksum(payload: Uint8Array): number {
  let sum = 0;
  for (let i = 0; i < payload.length; i++) {
    sum = (sum + payload[i]) >>> 0;
  }
  return sum;
}

export async function requestAdbUsbDevice(unfiltered = false): Promise<WebUSBDevice> {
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
          classCode: ADB_INTERFACE_CLASS,
          subclassCode: ADB_INTERFACE_SUBCLASS,
          protocolCode: ADB_INTERFACE_PROTOCOL,
        },
        { vendorId: 0x04e8 }, // Samsung
        { vendorId: 0x18d1 }, // Google
        { vendorId: 0x2717 }, // Xiaomi
        { vendorId: 0x2a70 }, // OnePlus
        { vendorId: 0x22b8 }, // Motorola
        { vendorId: 0x12d1 }, // Huawei
      ];

  try {
    return await usb.requestDevice({ filters: filters as Array<{ vendorId?: number; productId?: number; classCode?: number }> });
  } catch (err) {
    const error = err as DOMException & { message?: string };
    if (error.name === 'NotFoundError') {
      throw new Error(
        'دستگاه ADB انتخاب نشد یا پیدا نشد. مطمئن شوید «USB Debugging» در Developer Options گوشی مقصد روشن است و کابل دیتادار متصل شده است.'
      );
    }
    if (error.name === 'SecurityError') {
      throw new Error(
        'دسترسی WebUSB در iframe مسدود است. صفحه را مستقیم در تب مستقل Google Chrome باز کنید.'
      );
    }
    throw new Error(error.message || 'خطا در انتخاب دستگاه ADB.');
  }
}

export class AdbWebUsbSession {
  private device: WebUSBDevice;
  private interfaceNumber = -1;
  private epIn = -1;
  private epOut = -1;
  private epInPacketSize = 512;
  private nextLocalId = 1;
  private maxPayload = 4096;

  constructor(device: WebUSBDevice) {
    this.device = device;
  }

  public getUsbDevice(): WebUSBDevice {
    return this.device;
  }

  private async transferInExact(length: number, timeoutMs = 15000): Promise<Uint8Array> {
    const packetUnit = Math.max(64, this.epInPacketSize || 512);
    const out = new Uint8Array(length);
    let received = 0;

    while (received < length) {
      const remaining = length - received;
      const reqLen = Math.ceil(remaining / packetUnit) * packetUnit;

      const res = await new Promise<WebUSBInTransferResult>((resolve, reject) => {
        const timer = setTimeout(
          () => reject(new Error('زمان انتظار پاسخ ADB به پایان رسید (Timeout).')),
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
        throw new Error(`خطای دریافت داده ADB (وضعیت: ${res.status})`);
      }

      const chunk = new Uint8Array(res.data.buffer, res.data.byteOffset, res.data.byteLength);
      const toCopy = Math.min(chunk.length, remaining);
      out.set(chunk.subarray(0, toCopy), received);
      received += toCopy;
      if (chunk.length === 0) break;
    }

    return out;
  }

  private async sendPacket(
    command: number,
    arg0: number,
    arg1: number,
    payload: Uint8Array = new Uint8Array(0)
  ): Promise<void> {
    const header = new Uint8Array(24);
    const view = new DataView(header.buffer);
    view.setUint32(0, command, true);
    view.setUint32(4, arg0, true);
    view.setUint32(8, arg1, true);
    view.setUint32(12, payload.length, true);
    view.setUint32(16, calcAdbChecksum(payload), true);
    view.setUint32(20, (command ^ 0xffffffff) >>> 0, true);

    const hRes = await this.device.transferOut(this.epOut, header);
    if (hRes.status !== 'ok') {
      throw new Error(`ارسال هدر ADB ناموفق بود (${hRes.status})`);
    }
    if (payload.length > 0) {
      const pRes = await this.device.transferOut(this.epOut, payload);
      if (pRes.status !== 'ok') {
        throw new Error(`ارسال داده ADB ناموفق بود (${pRes.status})`);
      }
    }
  }

  private async readPacket(timeoutMs = 15000): Promise<AdbPacket> {
    const headerBytes = await this.transferInExact(24, timeoutMs);
    const view = new DataView(headerBytes.buffer, headerBytes.byteOffset, 24);
    const command = view.getUint32(0, true);
    const arg0 = view.getUint32(4, true);
    const arg1 = view.getUint32(8, true);
    const dataLength = view.getUint32(12, true);

    const payload =
      dataLength > 0 ? await this.transferInExact(dataLength, timeoutMs) : new Uint8Array(0);

    return { command, arg0, arg1, payload };
  }

  public async connectAndAuth(onLog: OdinLogCallback): Promise<string> {
    onLog('protocol', 'در حال جستجوی اینترفیس ADB (0xFF/0x42/0x01)...');
    if (!this.device.opened) {
      await this.device.open();
    }

    if (this.device.configuration === null && this.device.configurations.length > 0) {
      try {
        await this.device.selectConfiguration(this.device.configurations[0].configurationValue);
      } catch {
        // Already configured by Android host
      }
    }

    const config = this.device.configuration ?? this.device.configurations[0];
    if (!config) {
      throw new Error('پیکربندی USB روی دستگاه ADB فعال نشد.');
    }

    let foundIface = -1;
    let foundAlt = 0;
    let foundIn = -1;
    let foundOut = -1;
    let foundInSize = 512;

    for (const iface of config.interfaces) {
      for (const alt of iface.alternates) {
        if (
          alt.interfaceClass === ADB_INTERFACE_CLASS &&
          alt.interfaceSubclass === ADB_INTERFACE_SUBCLASS &&
          alt.interfaceProtocol === ADB_INTERFACE_PROTOCOL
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
        'اینترفیس ADB (0xFF/0x42/0x01) روی دستگاه یافت نشد. در گوشی مقصد وارد Settings → Developer Options شوید و گزینه USB Debugging را روشن کنید.'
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
        // ignore
      }
    }

    onLog('protocol', 'ارسال بسته CNXN به سرویس adbd گوشی مقصد...');
    const rsaKey = await getOrCreateAdbRsaKey();
    const hostBanner = new TextEncoder().encode('host::features=cmd,stat_v2,shell_v2\0');
    await this.sendPacket(A_CNXN, ADB_PROTOCOL_VERSION, ADB_MAX_DATA, hostBanner);

    let sentSignature = false;

    for (let step = 0; step < 6; step++) {
      // Allow up to 45s while user taps "Allow USB Debugging" on target phone screen
      const pkt = await this.readPacket(sentSignature ? 45000 : 12000);

      if (pkt.command === A_CNXN) {
        this.maxPayload = Math.max(4096, pkt.arg1);
        const banner = new TextDecoder('utf-8').decode(pkt.payload).replace(/\0+$/, '');
        onLog('success', `اتصال ADB برقرار شد (${banner}).`);
        return banner;
      }

      if (pkt.command === A_AUTH && pkt.arg0 === ADB_AUTH_TOKEN) {
        if (!sentSignature) {
          onLog('protocol', 'دریافت توکن احراز هویت ADB — امضای RSA-2048 ارسال می‌شود...');
          const sig = signAdbAuthToken(pkt.payload, rsaKey);
          await this.sendPacket(A_AUTH, ADB_AUTH_SIGNATURE, 0, sig);
          sentSignature = true;
        } else {
          onLog(
            'warn',
            'در انتظار تایید روی صفحه گوشی مقصد: لطفاً در گوشی دوم پنجره «Allow USB debugging / اجازه اشکال‌زدایی USB» را تایید (Allow) کنید...'
          );
          const pubKeyBytes = buildAndroidAdbPublicKey(rsaKey);
          await this.sendPacket(A_AUTH, ADB_AUTH_RSAPUBLICKEY, 0, pubKeyBytes);
        }
      }
    }

    throw new Error('احراز هویت ADB تکمیل نشد. لطفاً روی گوشی مقصد گزینه Allow را تایید کنید.');
  }

  /**
   * Executes a single ADB service/shell command and returns its full UTF-8 output.
   */
  public async runServiceCommand(service: string, timeoutMs = 15000): Promise<string> {
    const localId = this.nextLocalId++;
    const serviceBytes = new TextEncoder().encode(`${service}\0`);
    await this.sendPacket(A_OPEN, localId, 0, serviceBytes);

    let remoteId = 0;
    const chunks: Uint8Array[] = [];

    while (true) {
      const pkt = await this.readPacket(timeoutMs);

      if (pkt.command === A_OKAY && pkt.arg1 === localId) {
        remoteId = pkt.arg0;
        continue;
      }

      if (pkt.command === A_WRTE && pkt.arg1 === localId) {
        remoteId = pkt.arg0;
        if (pkt.payload.length > 0) {
          chunks.push(pkt.payload);
        }
        await this.sendPacket(A_OKAY, localId, remoteId);
        continue;
      }

      if (pkt.command === A_CLSE && pkt.arg1 === localId) {
        await this.sendPacket(A_CLSE, localId, pkt.arg0);
        break;
      }
    }

    const totalLen = chunks.reduce((sum, c) => sum + c.length, 0);
    const merged = new Uint8Array(totalLen);
    let offset = 0;
    for (const c of chunks) {
      merged.set(c, offset);
      offset += c.length;
    }
    return new TextDecoder('utf-8').decode(merged);
  }

  public async shell(command: string): Promise<string> {
    return this.runServiceCommand(`shell:${command}`, 20000);
  }

  public async reboot(target: '' | 'bootloader' | 'download' | 'recovery' | 'sideload'): Promise<void> {
    const localId = this.nextLocalId++;
    const payload = new TextEncoder().encode(`reboot:${target}\0`);
    await this.sendPacket(A_OPEN, localId, 0, payload);
    try {
      await this.readPacket(2000);
    } catch {
      // Expected: device disconnects immediately when rebooting
    }
  }

  public async fetchDeviceSummary(banner: string): Promise<AdbDeviceSummary> {
    const safeProp = async (cmd: string) => {
      try {
        return (await this.shell(cmd)).trim();
      } catch {
        return '';
      }
    };

    const model = await safeProp('getprop ro.product.model');
    const deviceCodename = await safeProp('getprop ro.product.device');
    const product = await safeProp('getprop ro.product.name');
    const androidVersion = await safeProp('getprop ro.build.version.release');
    const sdkVersion = await safeProp('getprop ro.build.version.sdk');
    const batteryRaw = await safeProp('dumpsys battery | grep level');

    const battMatch = batteryRaw.match(/(\d+)/);
    return {
      banner,
      model: model || 'Android Device',
      deviceCodename: deviceCodename || '—',
      product: product || '—',
      androidVersion: androidVersion || '—',
      sdkVersion: sdkVersion || '—',
      batteryLevel: battMatch ? `${battMatch[1]}%` : '—',
    };
  }

  public async disconnect(onLog: OdinLogCallback): Promise<void> {
    try {
      if (this.interfaceNumber >= 0 && this.device.opened) {
        await this.device.releaseInterface(this.interfaceNumber);
      }
      if (this.device.opened) {
        await this.device.close();
      }
      onLog('info', 'ارتباط ADB USB بسته شد.');
    } catch {
      // Device already disconnected
    }
  }
}
