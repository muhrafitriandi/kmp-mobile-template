#!/usr/bin/env node
// Size report of a release APK: file size, dex method references and what takes the space, compared with a baseline.
// Usage: node scripts/app-size.mjs <app.apk> <out.json> [baseline.json]
// Prints a Markdown table (CI appends it to the job summary) and writes the numbers to <out.json>, the next baseline.
// No dependencies: reads the zip central directory and the dex headers itself.
import { readFileSync, writeFileSync, existsSync } from 'node:fs';
import { inflateRawSync } from 'node:zlib';

const [apkPath, outPath, baselinePath] = process.argv.slice(2);
if (!apkPath || !outPath) {
  console.error('Usage: node scripts/app-size.mjs <app.apk> <out.json> [baseline.json]');
  process.exit(2);
}

/** Growth (in percent) of the APK size or the method count that gets a warning annotation. */
const WARN_GROWTH_PERCENT = 5;

const apk = readFileSync(apkPath);

/** The zip entries: name, compressed size and a reader for the uncompressed bytes. */
function zipEntries(buf) {
  const eocdSignature = 0x06054b50;
  let eocd = -1;
  for (let i = buf.length - 22; i >= Math.max(0, buf.length - 65557); i--) {
    if (buf.readUInt32LE(i) === eocdSignature) { eocd = i; break; }
  }
  if (eocd < 0) throw new Error(`${apkPath} is not a zip file`);
  const count = buf.readUInt16LE(eocd + 10);
  let p = buf.readUInt32LE(eocd + 16);
  const entries = [];
  for (let n = 0; n < count; n++) {
    const method = buf.readUInt16LE(p + 10);
    const compressed = buf.readUInt32LE(p + 20);
    const nameLength = buf.readUInt16LE(p + 28);
    const extraLength = buf.readUInt16LE(p + 30);
    const commentLength = buf.readUInt16LE(p + 32);
    const localHeader = buf.readUInt32LE(p + 42);
    const name = buf.toString('utf8', p + 46, p + 46 + nameLength);
    entries.push({
      name,
      compressed,
      read() {
        const start = localHeader + 30 + buf.readUInt16LE(localHeader + 26) + buf.readUInt16LE(localHeader + 28);
        const data = buf.subarray(start, start + compressed);
        return method === 0 ? data : inflateRawSync(data);
      },
    });
    p += 46 + nameLength + extraLength + commentLength;
  }
  return entries;
}

/** Where an entry's bytes go in the report. */
function part(name) {
  if (/^classes\d*\.dex$/.test(name)) return 'dex';
  if (name === 'resources.arsc' || name.startsWith('res/')) return 'resources';
  if (name.startsWith('lib/')) return 'native libraries';
  if (name.startsWith('assets/')) return 'assets';
  if (name.startsWith('META-INF/')) return 'META-INF';
  return 'other';
}

const entries = zipEntries(apk);
const parts = {};
let methods = 0;
let dexFiles = 0;
for (const entry of entries) {
  const key = part(entry.name);
  parts[key] = (parts[key] ?? 0) + entry.compressed;
  if (key === 'dex') {
    // method_ids_size: offset 0x58 of the dex header. Method references, the number the 64K limit counts.
    methods += entry.read().readUInt32LE(0x58);
    dexFiles++;
  }
}

const report = { apkBytes: apk.length, methods, dexFiles, parts };
writeFileSync(outPath, `${JSON.stringify(report, null, 2)}\n`);

const baseline = baselinePath && existsSync(baselinePath) ? JSON.parse(readFileSync(baselinePath, 'utf8')) : null;
const kib = (bytes) => `${(bytes / 1024).toFixed(1)} KiB`;
const delta = (now, before, format) => {
  if (before === undefined) return '';
  const diff = now - before;
  const percent = before === 0 ? 0 : (diff / before) * 100;
  return `${diff >= 0 ? '+' : '−'}${format(Math.abs(diff))} (${percent >= 0 ? '+' : ''}${percent.toFixed(1)} %)`;
};

const rows = [
  ['APK', kib(report.apkBytes), delta(report.apkBytes, baseline?.apkBytes, kib)],
  ['Dex method references', String(methods), delta(methods, baseline?.methods, String)],
  ['Dex files', String(dexFiles), delta(dexFiles, baseline?.dexFiles, String)],
  ...Object.keys(parts).sort().map((key) => [`· ${key}`, kib(parts[key]), delta(parts[key], baseline?.parts?.[key], kib)]),
];
console.log(`### Release APK size${baseline ? ' (compared with the last main build)' : ''}\n`);
console.log('| | Size | Change |\n| --- | --- | --- |');
for (const [name, value, change] of rows) console.log(`| ${name} | ${value} | ${change} |`);

if (baseline) {
  for (const [label, now, before] of [['APK size', report.apkBytes, baseline.apkBytes], ['Method count', methods, baseline.methods]]) {
    const growth = ((now - before) / before) * 100;
    if (growth > WARN_GROWTH_PERCENT) {
      console.error(`::warning title=${label} grew::${label} grew ${growth.toFixed(1)} % compared with the last main build`);
    }
  }
}
