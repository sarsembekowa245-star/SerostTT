"""Пересобирает подписанный APK как отдельное приложение: новый package, имя и иконка.

Использование: python scripts/win/rebrand.py <src.apk> <icon.png> <out-unsigned.apk>

Меняет в AndroidManifest.xml package на com.serost.serosttt и label на SerostTT,
подставляя иконку в слой foreground адаптивной иконки. Результат нужно подписать
(scripts/Sign.java), т.к. исходная подпись удаляется.
"""
import os
import re
import struct
import sys
import zipfile
import zlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from axml import patch_manifest, write_bitmap_xml

if len(sys.argv) != 4:
    sys.exit(__doc__)
SRC, ICON, OUT = sys.argv[1:4]

# Запасной bitmap-ресурс из TikTok 48.3.3 (res/d/st.png -> drawable/c2y).
# Для другой версии TikTok этот ID придётся найти заново через `aapt2 dump resources`.
ICON_BITMAP_ID = 0x7f040c35

with zipfile.ZipFile(SRC) as z:
    manifest = patch_manifest(z.read('AndroidManifest.xml'))
    foreground = write_bitmap_xml(ICON_BITMAP_ID)
    icon = open(ICON, 'rb').read()

replacements = {
    'AndroidManifest.xml': manifest,
    'res/a/arr.xml': foreground,
    'res/d/st.png': icon,
}

signature = re.compile(r'META-INF/[^/]+[.](RSA|SF|MF|DSA|EC)')

with zipfile.ZipFile(SRC) as zin, open(OUT, 'wb') as fout:
    zout = zipfile.ZipFile(fout, 'w', compresslevel=5)
    for old in zin.infolist():
        name = old.filename
        if signature.fullmatch(name):
            continue
        data = replacements.get(name)
        replaced = data is not None
        if data is None:
            data = zin.read(old)
        zi = zipfile.ZipInfo(name, old.date_time)
        zi.external_attr = old.external_attr
        zi.create_system = old.create_system
        if replaced:
            zi.compress_type = zipfile.ZIP_DEFLATED
        elif old.compress_type == zipfile.ZIP_STORED:
            # Нативные библиотеки должны остаться несжатыми и выровненными.
            zi.compress_type = zipfile.ZIP_STORED
            zi.file_size = len(data)
            zi.compress_size = len(data)
            zi.CRC = zlib.crc32(data) & 0xffffffff
            align = 16384 if name.endswith('.so') else 4
            pad = (-(fout.tell() + 30 + len(name.encode('utf-8')))) & (align - 1)
            if pad:
                while pad < 8:
                    pad += align
                zi.extra = struct.pack('<HHH', 0x35d9, pad - 4, align) + b'\0' * (pad - 6)
        else:
            zi.compress_type = zipfile.ZIP_DEFLATED
        zout.writestr(zi, data)
    zout.close()

print('written', OUT)
