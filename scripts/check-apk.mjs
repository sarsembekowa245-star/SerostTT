import {createHash} from 'node:crypto';
import {createReadStream} from 'node:fs';

const expected = '1440dacb5f574e5fa2a4d0010914e056543e2667395cad8978a662e0db8cf890';
const apk = process.argv[2] ?? new URL('../Tiktok.apk', import.meta.url);
try {
  const hash = createHash('sha256');
  for await (const chunk of createReadStream(apk)) hash.update(chunk);
  const digest = hash.digest('hex');
  if (digest !== expected) throw new Error('Файл отличается от исходного APK 48.3.3. SHA-256 ' + digest);
  console.log('TikTok 48.3.3 · com.zhiliaoapp.musically · SHA-256 совпадает');
} catch (error) {
  console.error(error.message);
  process.exitCode = 1;
}
