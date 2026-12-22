"""Диагностика APK: схемы подписи, выравнивание STORED-записей, дубликаты."""
import struct
import sys
import zipfile

apk = sys.argv[1]
data = open(apk, 'rb').read()

# EOCD: ищем сигнатуру с конца
pos = data.rfind(b'PK\x05\x06')
eocd = struct.unpack_from('<IHHHHIIH', data, pos)
_, _, _, _, _, cd_size, cd_off, _ = eocd
print('central directory at', cd_off, 'size', cd_size)

# APK Signing Block находится непосредственно перед central directory
if data[cd_off - 16:cd_off] == b'APK Sig Block 42':
    block_size = struct.unpack_from('<Q', data, cd_off - 24)[0]
    start = cd_off - 8 - block_size
    pairs = []
    p = start + 8
    while p < cd_off - 24:
        length = struct.unpack_from('<Q', data, p)[0]
        pid = struct.unpack_from('<I', data, p + 8)[0]
        pairs.append(pid)
        p += 8 + length
    names = {0x7109871a: 'v2', 0xf05368c0: 'v3', 0x1b93ad61: 'v3.1', 0x2146444e: 'source-stamp'}
    print('signing block pairs:', [names.get(x, hex(x)) for x in pairs])
else:
    print('NO APK Signing Block (v2/v3 missing)')

# v1
with zipfile.ZipFile(apk) as z:
    names = z.namelist()
    v1 = [n for n in names if n.endswith('.SF')]
    print('v1 signature files:', v1)

    # выравнивание данных STORED-записей
    bad_align = []
    for i in z.infolist():
        if i.compress_type != zipfile.ZIP_STORED:
            continue
        header_off = i.header_offset
        name_len, extra_len = struct.unpack_from('<HH', data, header_off + 26)
        data_off = header_off + 30 + name_len + extra_len
        align = 16384 if i.filename.endswith('.so') else 4
        if data_off % align:
            bad_align.append((i.filename, data_off % align))
    print('misaligned stored entries:', len(bad_align), bad_align[:5])

    dupes = sorted({n for n in names if names.count(n) > 1})
    print('duplicate entries:', dupes[:5] if dupes else 'none')
