"""Режет APK на части < 100 МБ для GitHub и пишет JOIN.txt с инструкцией.

Использование: python scripts/win/split-apk.py <apk> <outdir> [chunk-mb]
"""
import hashlib
import os
import sys

if len(sys.argv) < 3:
    sys.exit(__doc__)
apk, outdir = sys.argv[1], sys.argv[2]
chunk = int(sys.argv[3]) * 1024 * 1024 if len(sys.argv) > 3 else 95 * 1024 * 1024

os.makedirs(outdir, exist_ok=True)
base = os.path.basename(apk)
for old in os.listdir(outdir):
    if old.startswith(base + '.part'):
        os.remove(os.path.join(outdir, old))

h = hashlib.sha256()
parts = []
with open(apk, 'rb') as f:
    n = 0
    while True:
        data = f.read(chunk)
        if not data:
            break
        h.update(data)
        n += 1
        name = '%s.part%02d' % (base, n)
        open(os.path.join(outdir, name), 'wb').write(data)
        parts.append(name)
        print(name, len(data))

join_cmd = 'copy /b ' + '+'.join(parts) + ' ' + base
cat_cmd = 'cat %s.part* > %s' % (base, base)
with open(os.path.join(outdir, 'JOIN.txt'), 'w', encoding='utf-8') as f:
    f.write('SerostTT - один APK, разложенный на части (каждая < 100 MB, чтобы GitHub принял файлы).\n\n')
    f.write('Собрать обратно (Windows, cmd):\n  %s\n\n' % join_cmd)
    f.write('Linux/macOS:\n  %s\n\n' % cat_cmd)
    f.write('Проверка целостности (SHA-256): %s\n' % h.hexdigest())
    f.write('Установите собранный APK на Android 6+.\n')
print('sha256:', h.hexdigest())
