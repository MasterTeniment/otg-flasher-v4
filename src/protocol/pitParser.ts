import { PitData, PitEntry } from '../types/odin';

export const PIT_MAGIC = 0x12349876;
const PIT_HEADER_SIZE = 28;
const PIT_ENTRY_SIZE = 132;

function readCString(bytes: Uint8Array, offset: number, maxLen: number): string {
  let end = offset;
  const limit = Math.min(offset + maxLen, bytes.length);
  while (end < limit && bytes[end] !== 0) {
    end++;
  }
  const decoder = new TextDecoder('ascii');
  return decoder.decode(bytes.subarray(offset, end)).trim();
}

function writeCString(target: Uint8Array, offset: number, maxLen: number, value: string): void {
  const encoder = new TextEncoder();
  const encoded = encoder.encode(value);
  const len = Math.min(encoded.length, maxLen - 1);
  for (let i = 0; i < len; i++) {
    target[offset + i] = encoded[i];
  }
  target[offset + len] = 0;
}

/**
 * Parses a genuine Samsung binary PIT (Partition Information Table) buffer.
 * Header: 28 bytes (magic LE 0x12349876, count uint32, 20 bytes metadata)
 * Entries: N * 132 bytes each.
 */
export function parsePitBuffer(buffer: ArrayBuffer, sourceLabel: string): PitData {
  if (buffer.byteLength < PIT_HEADER_SIZE) {
    throw new Error('اندازه فایل PIT از حداقل هدر استاندارد (۲۸ بایت) کمتر است.');
  }

  const view = new DataView(buffer);
  const bytes = new Uint8Array(buffer);
  const magic = view.getUint32(0, true);

  if (magic !== PIT_MAGIC) {
    throw new Error(
      `امضای استاندارد PIT نامعتبر است (دریافت شده: 0x${magic.toString(16).toUpperCase()}، مورد انتظار: 0x12349876).`
    );
  }

  const entryCount = view.getUint32(4, true);
  if (entryCount === 0 || entryCount > 512) {
    throw new Error(`تعداد پارتیشن‌های ثبت‌شده در PIT غیرعادی است (${entryCount}).`);
  }

  const expectedMinSize = PIT_HEADER_SIZE + entryCount * PIT_ENTRY_SIZE;
  if (buffer.byteLength < expectedMinSize) {
    throw new Error(
      `بافر PIT ناقص است: برای ${entryCount} پارتیشن حداقل ${expectedMinSize} بایت نیاز است.`
    );
  }

  const comTar2 = readCString(bytes, 8, 8) || 'COM_TAR2';
  const cpuBlId = readCString(bytes, 16, 8) || 'EXYNOS/QCOM';
  const luCount = view.getUint16(24, true);

  const entries: PitEntry[] = [];

  for (let i = 0; i < entryCount; i++) {
    const base = PIT_HEADER_SIZE + i * PIT_ENTRY_SIZE;
    const binaryType = view.getUint32(base + 0, true);
    const deviceType = view.getUint32(base + 4, true);
    const partitionId = view.getUint32(base + 8, true);
    const attributes = view.getUint32(base + 12, true);
    const updateAttributes = view.getUint32(base + 16, true);
    const blockSizeOrOffset = view.getUint32(base + 20, true);
    const blockCount = view.getUint32(base + 24, true);
    const fileOffset = view.getUint32(base + 28, true);
    const fileSize = view.getUint32(base + 32, true);

    const partitionName = readCString(bytes, base + 36, 32);
    const flashFilename = readCString(bytes, base + 68, 32);
    const fotaFilename = readCString(bytes, base + 100, 32);

    entries.push({
      binaryType,
      deviceType,
      partitionId,
      attributes,
      updateAttributes,
      blockSizeOrOffset,
      blockCount,
      fileOffset,
      fileSize,
      partitionName,
      flashFilename,
      fotaFilename,
    });
  }

  return {
    magic,
    entryCount,
    comTar2,
    cpuBlId,
    luCount,
    sourceLabel,
    entries,
  };
}

/**
 * Matches a firmware file name (e.g. "boot.img.lz4" or "sboot.bin") against a parsed PIT table.
 */
export function matchFileToPit(fileName: string, pit: PitData | null): PitEntry | null {
  if (!pit) return null;
  const cleanName = fileName.split('/').pop()?.toLowerCase() ?? '';
  const withoutLz4 = cleanName.endsWith('.lz4') ? cleanName.slice(0, -4) : cleanName;
  const baseStem = withoutLz4.replace(/\.(img|bin|mbn|elf|ext4)$/, '');

  for (const entry of pit.entries) {
    const flashLower = entry.flashFilename.toLowerCase();
    if (flashLower && (flashLower === cleanName || flashLower === withoutLz4)) {
      return entry;
    }
  }

  for (const entry of pit.entries) {
    const partLower = entry.partitionName.toLowerCase();
    if (partLower && partLower === baseStem) {
      return entry;
    }
  }

  return null;
}

export function getDeviceTypeLabel(deviceType: number): string {
  switch (deviceType) {
    case 0:
      return 'OneNAND';
    case 1:
      return 'NAND';
    case 2:
      return 'eMMC';
    case 3:
      return 'SPI';
    case 4:
      return 'IDE';
    case 8:
      return 'UFS';
    default:
      return `Type ${deviceType}`;
  }
}

/**
 * Generates a valid binary PIT buffer representing a Samsung Galaxy UFS layout.
 * Used exclusively when the user explicitly activates Safe Practice Mode.
 */
export function buildPracticePitBuffer(): ArrayBuffer {
  const sampleEntries: Array<{
    binaryType: number;
    deviceType: number;
    id: number;
    blocks: number;
    name: string;
    file: string;
  }> = [
    { binaryType: 0, deviceType: 8, id: 1, blocks: 2048, name: 'BOOTLOADER', file: 'sboot.bin' },
    { binaryType: 0, deviceType: 8, id: 2, blocks: 1024, name: 'TZSW', file: 'tzsw.img' },
    { binaryType: 0, deviceType: 8, id: 3, blocks: 512, name: 'VBMETA', file: 'vbmeta.img' },
    { binaryType: 0, deviceType: 8, id: 4, blocks: 512, name: 'VBMETA_SYSTEM', file: 'vbmeta_system.img' },
    { binaryType: 0, deviceType: 8, id: 10, blocks: 16384, name: 'BOOT', file: 'boot.img' },
    { binaryType: 0, deviceType: 8, id: 11, blocks: 16384, name: 'INIT_BOOT', file: 'init_boot.img' },
    { binaryType: 0, deviceType: 8, id: 12, blocks: 24576, name: 'VENDOR_BOOT', file: 'vendor_boot.img' },
    { binaryType: 0, deviceType: 8, id: 13, blocks: 24576, name: 'RECOVERY', file: 'recovery.img' },
    { binaryType: 0, deviceType: 8, id: 14, blocks: 8192, name: 'DTBO', file: 'dtbo.img' },
    { binaryType: 0, deviceType: 8, id: 20, blocks: 2621440, name: 'SUPER', file: 'super.img' },
    { binaryType: 0, deviceType: 8, id: 21, blocks: 153600, name: 'PRISM', file: 'prism.img' },
    { binaryType: 0, deviceType: 8, id: 22, blocks: 32768, name: 'OPTICS', file: 'optics.img' },
    { binaryType: 0, deviceType: 8, id: 23, blocks: 163840, name: 'CACHE', file: 'cache.img' },
    { binaryType: 0, deviceType: 8, id: 24, blocks: 16384, name: 'OMR', file: 'omr.img' },
    { binaryType: 1, deviceType: 8, id: 30, blocks: 40960, name: 'RADIO', file: 'modem.bin' },
    { binaryType: 1, deviceType: 8, id: 31, blocks: 8192, name: 'CP_DEBUG', file: 'modem_debug.bin' },
    { binaryType: 0, deviceType: 8, id: 40, blocks: 28835840, name: 'USERDATA', file: 'userdata.img' },
  ];

  const totalSize = PIT_HEADER_SIZE + sampleEntries.length * PIT_ENTRY_SIZE;
  const buffer = new ArrayBuffer(totalSize);
  const view = new DataView(buffer);
  const bytes = new Uint8Array(buffer);

  view.setUint32(0, PIT_MAGIC, true);
  view.setUint32(4, sampleEntries.length, true);
  writeCString(bytes, 8, 8, 'COM_TAR2');
  writeCString(bytes, 16, 8, 'SM-S918B');
  view.setUint16(24, 6, true);

  let runningOffset = 64;
  sampleEntries.forEach((item, idx) => {
    const base = PIT_HEADER_SIZE + idx * PIT_ENTRY_SIZE;
    view.setUint32(base + 0, item.binaryType, true);
    view.setUint32(base + 4, item.deviceType, true);
    view.setUint32(base + 8, item.id, true);
    view.setUint32(base + 12, 5, true); // RW attribute
    view.setUint32(base + 16, 1, true); // FOTA/Odin updateable
    view.setUint32(base + 20, runningOffset, true);
    view.setUint32(base + 24, item.blocks, true);
    view.setUint32(base + 28, 0, true);
    view.setUint32(base + 32, 0, true);
    writeCString(bytes, base + 36, 32, item.name);
    writeCString(bytes, base + 68, 32, item.file);
    writeCString(bytes, base + 100, 32, '');
    runningOffset += item.blocks;
  });

  return buffer;
}
