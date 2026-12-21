import {readFileSync} from 'node:fs';
import assert from 'node:assert/strict';
function entries(file) {
  const list = readFileSync(file, 'utf8');
  const result = new Map();
  for (const row of list.split('\n')) {
    const m = row.match(/^\s*(\d+)\s+\S+\s+\d+\s+\S+\s+\S+\s+\S+\s+([0-9a-f]{8})\s+(.+)$/);
    // После локальной подписи сертификаты и метка исходного издателя меняются.
    if (!m || m[3] === 'stamp-cert-sha256' || /^META-INF\/[^/]+\.(RSA|SF|MF|DSA|EC)$/.test(m[3])) continue;
    assert(!result.has(m[3]));
    result.set(m[3], m[1]+':'+m[2]);
  }
  return result;
}
const old = entries(process.argv[2]), updated = entries(process.argv[3]);
assert(old.has('AndroidManifest.xml') && old.has('classes32.dex'));
assert.deepEqual([...old.keys()].filter(k=>updated.get(k)!==old.get(k)).sort(),['classes2.dex','classes32.dex']);
assert.deepEqual([...updated.keys()].filter(k=>!old.has(k)).sort(),['assets/serost/mascot.jpg','classes58.dex']);
console.log('Verified APK contents by size and CRC, unchanged entries:',old.size-2);
