"""Распаковка APK в папку (длинные имена обрабатываются через префикс \\\\?\\)."""
import os
import sys
import zipfile

apk, out = sys.argv[1], sys.argv[2]
prefix = '\\\\?\\' + os.path.abspath(out)
z = zipfile.ZipFile(apk)
errors = 0
for i, info in enumerate(z.infolist(), 1):
    target = os.path.join(prefix, info.filename.replace('/', '\\'))
    if info.is_dir():
        os.makedirs(target, exist_ok=True)
        continue
    os.makedirs(os.path.dirname(target), exist_ok=True)
    try:
        with z.open(info) as src, open(target, 'wb') as dst:
            dst.write(src.read())
    except OSError as e:
        errors += 1
        print('FAIL', info.filename, e)
    if i % 5000 == 0:
        print(i, 'entries...')
print('done, errors:', errors)
