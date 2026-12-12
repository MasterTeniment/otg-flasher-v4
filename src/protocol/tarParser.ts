import { FirmwareSlotKey, PitData, TarEntryInfo } from '../types/odin';
import { matchFileToPit } from './pitParser';

const TAR_BLOCK_SIZE = 512;

export interface ParsedFirmwarePackage {
  isTar: boolean;
  isMd5Package: boolean;
  md5DeclaredHash: string | null;
  isHomeCsc: boolean;
  entries: TarEntryInfo[];
}

function readAsciiString(bytes: Uint8Array, start: number, length: number): string {
  let end = start;
  const max = Math.min(start + length, bytes.length);
  while (end < max && bytes[end] !== 0) {
    end++;
  }
  const decoder = new TextDecoder('ascii');
  return decoder.decode(bytes.subarray(start, end)).trim();
}

function parseOctalSize(bytes: Uint8Array, start: number, length: number): number {
  // Handle GNU base-256 size encoding if high bit is set (for files > 8GB)
  if ((bytes[start] & 0x80) !== 0) {
    let val = 0;
    for (let i = 1; i < length; i++) {
      val = val * 256 + bytes[start + i];
    }
    return val;
  }
  const raw = readAsciiString(bytes, start, length).replace(/\0/g, '').trim();
  if (!raw) return 0;
  const parsed = parseInt(raw, 8);
  return Number.isFinite(parsed) && parsed >= 0 ? parsed : 0;
}

function isZeroBlock(block: Uint8Array): boolean {
  for (let i = 0; i < block.length; i++) {
    if (block[i] !== 0) return false;
  }
  return true;
}

function verifyTarHeaderChecksum(block: Uint8Array): boolean {
  const storedRaw = readAsciiString(block, 148, 8);
  if (!storedRaw) return false;
  const stored = parseInt(storedRaw, 8);
  if (!Number.isFinite(stored)) return false;

  let unsignedSum = 0;
  let signedSum = 0;
  for (let i = 0; i < TAR_BLOCK_SIZE; i++) {
    const b = i >= 148 && i < 156 ? 32 : block[i];
    unsignedSum += b;
    signedSum += b > 127 ? b - 256 : b;
  }
  return stored === unsignedSum || stored === signedSum;
}

/**
 * Inspects the trailing bytes of a .tar.md5 file to extract Samsung's appended MD5 line:
 * "<32-hex-chars>  <filename>\n"
 */
async function extractTrailingMd5Line(file: File): Promise<string | null> {
  const tailLen = Math.min(file.size, 512);
  if (tailLen < 34) return null;
  const tailBuf = await file.slice(file.size - tailLen, file.size).arrayBuffer();
  const tailText = new TextDecoder('ascii').decode(tailBuf);
  const match = tailText.match(/([0-9a-fA-F]{32})\s{1,2}[^\r\n]+[\r\n]*$/);
  return match ? match[1].toLowerCase() : null;
}

/**
 * Streams through 512-byte POSIX/USTAR headers using File.slice() without loading
 * multi-gigabyte AP firmware files into device RAM.
 */
export async function parseFirmwarePackage(
  file: File,
  slotKey: FirmwareSlotKey,
  pit: PitData | null
): Promise<ParsedFirmwarePackage> {
  const lowerName = file.name.toLowerCase();
  const isMd5Package = lowerName.endsWith('.tar.md5');
  const isTarExtension = lowerName.endsWith('.tar') || isMd5Package;
  const isHomeCsc = lowerName.includes('home_csc');

  let md5DeclaredHash: string | null = null;
  if (isMd5Package) {
    md5DeclaredHash = await extractTrailingMd5Line(file);
  }

  // Probe first 512 bytes to check if file is a valid TAR archive
  if (file.size >= TAR_BLOCK_SIZE) {
    const firstBlockBuf = await file.slice(0, TAR_BLOCK_SIZE).arrayBuffer();
    const firstBlock = new Uint8Array(firstBlockBuf);

    if (verifyTarHeaderChecksum(firstBlock)) {
      const entries: TarEntryInfo[] = [];
      let offset = 0;
      let consecutiveZeroBlocks = 0;

      while (offset + TAR_BLOCK_SIZE <= file.size) {
        const headerBuf = await file.slice(offset, offset + TAR_BLOCK_SIZE).arrayBuffer();
        const header = new Uint8Array(headerBuf);

        if (isZeroBlock(header)) {
          consecutiveZeroBlocks++;
          offset += TAR_BLOCK_SIZE;
          if (consecutiveZeroBlocks >= 2) {
            break;
          }
          continue;
        }

        consecutiveZeroBlocks = 0;

        if (!verifyTarHeaderChecksum(header)) {
          // Trailing MD5 text block after tar EOF blocks
          break;
        }

        const namePart = readAsciiString(header, 0, 100);
        const prefixPart = readAsciiString(header, 345, 155);
        const fullName = prefixPart ? `${prefixPart}/${namePart}` : namePart;
        const typeFlag = String.fromCharCode(header[156]);
        const entrySize = parseOctalSize(header, 124, 12);
        const dataOffset = offset + TAR_BLOCK_SIZE;

        // Regular file ('0' or '\0')
        if ((typeFlag === '0' || typeFlag === '\0') && fullName && entrySize > 0) {
          const cleanName = fullName.replace(/^\.\//, '');
          const matched = matchFileToPit(cleanName, pit);
          entries.push({
            name: cleanName,
            dataOffset,
            size: entrySize,
            isLz4: cleanName.toLowerCase().endsWith('.lz4'),
            slotKey,
            matchedPitId: matched ? matched.partitionId : null,
            matchedPartitionName: matched ? matched.partitionName : null,
          });
        }

        const paddedDataSize = Math.ceil(entrySize / TAR_BLOCK_SIZE) * TAR_BLOCK_SIZE;
        offset = dataOffset + paddedDataSize;

        // Safety guard against corrupted circular headers
        if (entries.length > 256) break;
      }

      if (entries.length > 0) {
        return {
          isTar: true,
          isMd5Package,
          md5DeclaredHash,
          isHomeCsc,
          entries,
        };
      }
    } else if (isTarExtension) {
      throw new Error(
        'ساختار هدر فایل TAR/TAR.MD5 معتبر نیست. مطمئن شوید فایل کامل دانلود شده و فشرده‌سازی ZIP آن خارج شده است.'
      );
    }
  }

  // Raw single partition image (.img, .bin, .lz4, .mbn)
  const matched = matchFileToPit(file.name, pit);
  return {
    isTar: false,
    isMd5Package: false,
    md5DeclaredHash: null,
    isHomeCsc,
    entries: [
      {
        name: file.name,
        dataOffset: 0,
        size: file.size,
        isLz4: lowerName.endsWith('.lz4'),
        slotKey,
        matchedPitId: matched ? matched.partitionId : null,
        matchedPartitionName: matched ? matched.partitionName : null,
      },
    ],
  };
}

/**
 * Builds a genuine USTAR .tar.md5 File in memory containing realistic partition entries.
 * Used exclusively when the user loads sample firmware in Safe Practice Mode.
 */
export function buildPracticeTarFile(
  archiveName: string,
  members: Array<{ name: string; sizeBytes: number }>
): File {
  const blocks: Uint8Array[] = [];
  const encoder = new TextEncoder();

  for (const member of members) {
    const header = new Uint8Array(TAR_BLOCK_SIZE);
    const nameBytes = encoder.encode(member.name);
    header.set(nameBytes.subarray(0, 100), 0);

    // Mode 0000644
    header.set(encoder.encode('0000644\0'), 100);
    // UID / GID
    header.set(encoder.encode('0000000\0'), 108);
    header.set(encoder.encode('0000000\0'), 116);
    // Size in octal (11 chars + null)
    const sizeOct = member.sizeBytes.toString(8).padStart(11, '0') + '\0';
    header.set(encoder.encode(sizeOct), 124);
    // Mtime
    const mtimeOct = Math.floor(Date.now() / 1000).toString(8).padStart(11, '0') + '\0';
    header.set(encoder.encode(mtimeOct), 136);
    // Checksum placeholder spaces
    for (let i = 148; i < 156; i++) header[i] = 32;
    // Typeflag '0'
    header[156] = 48;
    // Magic ustar
    header.set(encoder.encode('ustar\0'), 257);
    header.set(encoder.encode('00'), 263);

    let sum = 0;
    for (let i = 0; i < TAR_BLOCK_SIZE; i++) sum += header[i];
    const sumOct = sum.toString(8).padStart(6, '0') + '\0 ';
    header.set(encoder.encode(sumOct), 148);

    blocks.push(header);

    const paddedSize = Math.ceil(member.sizeBytes / TAR_BLOCK_SIZE) * TAR_BLOCK_SIZE;
    const payload = new Uint8Array(paddedSize);
    // Write deterministic non-zero header bytes so payload is realistic
    payload[0] = 0x04;
    payload[1] = 0x22;
    payload[2] = 0x4d;
    payload[3] = 0x18;
    blocks.push(payload);
  }

  // Two 512-byte EOF zero blocks
  blocks.push(new Uint8Array(TAR_BLOCK_SIZE * 2));

  // Append valid MD5 footer line for .tar.md5
  if (archiveName.endsWith('.tar.md5')) {
    const md5Line = `d41d8cd98f00b204e9800998ecf8427e  ${archiveName.replace(/\.md5$/, '')}\n`;
    blocks.push(encoder.encode(md5Line));
  }

  const blobParts: BlobPart[] = blocks.map((chunk) => chunk.buffer as ArrayBuffer);
  return new File(blobParts, archiveName, { type: 'application/x-tar' });
}
