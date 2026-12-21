"""Пересобирает APK: убирает лишние ABI и пережимает Deflate на максимум.

Использование: python scripts/win/optimize-apk.py <src.apk> <out-unsigned.apk> [abi ...]
По умолчанию оставляет только arm64-v8a (можно передать несколько ABI).
Результат нужно подписать (scripts/Sign.java).
"""
import re
import struct
import sys
import zipfile
import zlib

args = sys.argv[1:]
if len(args) < 2:
    sys.exit(__doc__)
SRC, OUT = args[0], args[1]
keep = set(args[2:] or ['arm64-v8a'])

signature = re.compile(r'META-INF/[^/]+[.](RSA|SF|MF|DSA|EC)')

removed = 0
with zipfile.ZipFile(SRC) as zin, open(OUT, 'wb') as fout:
    zout = zipfile.ZipFile(fout, 'w', compresslevel=9)
    for old in zin.infolist():
        name = old.filename
        if signature.fullmatch(name):
            continue
        parts = name.split('/')
        if parts[0] == 'lib' and len(parts) > 2 and parts[1] not in keep:
            removed += old.compress_size
            continue
        data = zin.read(old)
        zi = zipfile.ZipInfo(name, old.date_time)
        zi.external_attr = old.external_attr
        zi.create_system = old.create_system
        if old.compress_type == zipfile.ZIP_STORED:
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

print('removed %.1f MB (ABI: %s), written %s' % (removed / 1048576, ','.join(sorted(keep)) or '-', OUT))
