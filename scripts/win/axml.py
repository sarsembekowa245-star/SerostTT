"""Minimal Android binary XML (AXML) tools: string-pool editing and a bitmap-drawable writer."""
import struct


def decode_pool(data, off):
    t, hs, sz = struct.unpack_from('<HHI', data, off)
    if t != 1:
        raise ValueError('not a string pool at %d' % off)
    count, scount, flags, sstart, ststart = struct.unpack_from('<IIIII', data, off + 8)
    utf8 = bool(flags & 0x100)
    offsets = [struct.unpack_from('<I', data, off + 28 + 4 * i)[0] for i in range(count)]
    style_offsets = [struct.unpack_from('<I', data, off + 28 + 4 * count + 4 * i)[0] for i in range(scount)]
    base = off + sstart
    strings = []
    for o in offsets:
        p = base + o
        if utf8:
            n = data[p]; p += 1
            if n & 0x80: p += 1
            blen = data[p]; p += 1
            if blen & 0x80:
                blen = ((blen & 0x7f) << 8) | data[p]; p += 1
            strings.append(bytes(data[p:p + blen]).decode('utf-8', 'surrogatepass'))
        else:
            n = struct.unpack_from('<H', data, p)[0]; p += 2
            if n & 0x8000:
                n = ((n & 0x7fff) << 16) | struct.unpack_from('<H', data, p)[0]; p += 2
            strings.append(bytes(data[p:p + n * 2]).decode('utf-16-le', 'surrogatepass'))
    style_data = bytes(data[off + ststart:off + sz]) if scount else b''
    return strings, utf8, sz, style_offsets, style_data


def encode_pool(strings, utf8=True, style_offsets=None, style_data=b''):
    offsets = []
    blob = bytearray()
    for s in strings:
        offsets.append(len(blob))
        if utf8:
            raw = s.encode('utf-8', 'surrogatepass')
            cl = len(s.encode('utf-16-le', 'surrogatepass')) // 2
            if cl > 0x7f:
                blob += bytes([0x80 | (cl >> 8), cl & 0xff])
            else:
                blob.append(cl)
            bl = len(raw)
            if bl > 0x7f:
                blob += bytes([0x80 | (bl >> 8), bl & 0xff])
            else:
                blob.append(bl)
            blob += raw + b'\0'
        else:
            raw = s.encode('utf-16-le', 'surrogatepass')
            n = len(raw) // 2
            if n > 0x7fff:
                blob += struct.pack('<HH', 0x8000 | (n >> 16), n & 0xffff)
            else:
                blob += struct.pack('<H', n)
            blob += raw + b'\0\0'
        while len(blob) & 3:
            blob.append(0)
    while len(blob) & 3:
        blob.append(0)
    sc = len(style_offsets) if style_offsets else 0
    sstart = 28 + 4 * len(strings) + 4 * sc
    ststart = sstart + len(blob) if sc else 0
    size = sstart + len(blob) + len(style_data)
    out = struct.pack('<HHI', 1, 28, size) + struct.pack('<IIIII', len(strings), sc, 0x100 if utf8 else 0, sstart, ststart)
    out += b''.join(struct.pack('<I', o) for o in offsets)
    if sc:
        out += b''.join(struct.pack('<I', o) for o in style_offsets)
    out += bytes(blob) + style_data
    return out


def iter_elements(data, start):
    off = start
    while off + 8 <= len(data):
        t, hs, sz = struct.unpack_from('<HHI', data, off)
        if sz == 0:
            break
        if t == 0x0102:
            yield off
        off += sz


def patch_manifest(data):
    data = bytearray(data)
    strings, utf8, pool_size, style_offsets, style_data = decode_pool(data, 8)
    targets = []  # (attr_offset, new_value)
    for off in iter_elements(data, 8 + pool_size):
        name = strings[struct.unpack_from('<I', data, off + 20)[0]]
        a_start, a_size, a_count = struct.unpack_from('<HHH', data, off + 24)
        for i in range(a_count):
            p = off + 16 + a_start + i * a_size
            an = strings[struct.unpack_from('<I', data, p + 4)[0]]
            if name == 'manifest' and an == 'package':
                targets.append((p, 'com.serost.serosttt'))
            elif name == 'application' and an == 'label':
                targets.append((p, 'SerostTT'))
    if len(targets) != 2:
        raise ValueError('expected package + application label, found %d attributes' % len(targets))
    new_strings = list(strings)
    for p, value in targets:
        if value in new_strings:
            idx = new_strings.index(value)
        else:
            new_strings.append(value)
            idx = len(new_strings) - 1
        struct.pack_into('<I', data, p + 8, idx)   # rawValue
        data[p + 15] = 0x03                         # TYPE_STRING
        struct.pack_into('<I', data, p + 16, idx)   # typed data
    new_pool = encode_pool(new_strings, utf8, style_offsets, style_data)
    rest = bytes(data[8 + pool_size:])
    return struct.pack('<HHI', 0x0003, 8, 8 + len(new_pool) + len(rest)) + new_pool + rest


def write_bitmap_xml(ref_id, gravity=0x77):
    """Builds a binary XML <bitmap android:src="@ref" android:gravity="fill"/> drawable."""
    strings = ['android', 'http://schemas.android.com/apk/res/android', 'bitmap', 'src', 'gravity', 'fill']
    pool = encode_pool(strings, True)
    resmap_values = [0, 0, 0, 0x01010119, 0x010100af, 0]
    resmap = struct.pack('<HHI', 0x0180, 8, 8 + 4 * len(resmap_values))
    resmap += b''.join(struct.pack('<I', v) for v in resmap_values)
    ns_start = struct.pack('<HHIIIII', 0x0100, 16, 24, 1, 0xffffffff, 0, 1)
    n = 2
    elem_size = 16 + 20 + 20 * n
    elem = struct.pack('<HHIII', 0x0102, 16, elem_size, 1, 0xffffffff)
    elem += struct.pack('<II', 0xffffffff, 2)
    elem += struct.pack('<HHHHHH', 20, 20, n, 0, 0, 0)
    elem += struct.pack('<III', 0, 3, 0xffffffff) + struct.pack('<HBBI', 8, 0, 0x01, ref_id)
    elem += struct.pack('<III', 0, 4, 5) + struct.pack('<HBBI', 8, 0, 0x11, gravity)
    elem_end = struct.pack('<HHIII', 0x0103, 16, 24, 1, 0xffffffff) + struct.pack('<II', 0xffffffff, 2)
    ns_end = struct.pack('<HHIIIII', 0x0101, 16, 24, 1, 0xffffffff, 0, 1)
    body = pool + resmap + ns_start + elem + elem_end + ns_end
    return struct.pack('<HHI', 0x0003, 8, 8 + len(body)) + body
