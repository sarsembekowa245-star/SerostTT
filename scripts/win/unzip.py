"""Minimal Info-ZIP compatible unzip shim (p, t, l/v, o extraction)."""
import sys
import zipfile


def method_name(t):
    return {0: 'Stored', 8: 'Defl:N', 9: 'Defl:X', 12: 'BZip2', 14: 'LZMA', 93: 'Zstd'}.get(t, 'Defl:N')


def main(argv):
    if hasattr(sys.stdout, 'reconfigure'):
        sys.stdout.reconfigure(newline='\n', errors='backslashreplace')
    flags = ''
    args = []
    for a in argv:
        if a.startswith('-') and len(a) > 1 and not args:
            flags += a[1:]
        else:
            args.append(a)
    if not args:
        print('unzip shim: archive required', file=sys.stderr)
        return 1
    archive, names = args[0], args[1:]
    if not zipfile.is_zipfile(archive):
        print('End-of-central-directory signature not found in %s' % archive, file=sys.stderr)
        return 9
    with zipfile.ZipFile(archive) as z:
        if 'p' in flags:
            for n in names:
                try:
                    data = z.read(n)
                except KeyError:
                    print('caution: filename not matched:  %s' % n, file=sys.stderr)
                    return 11
                sys.stdout.buffer.write(data)
                sys.stdout.buffer.flush()
            return 0
        if 't' in flags:
            bad = z.testzip()
            if bad is not None:
                print('error:  %s bad CRC' % bad, file=sys.stderr)
                return 3
            print('No errors detected in compressed data of %s.' % archive)
            return 0
        if 'l' in flags or 'v' in flags:
            infos = z.infolist()
            if names:
                infos = [i for i in infos if i.filename in names]
            print('Archive:  %s' % archive)
            print(' Length   Method    Size  Cmpr    Date    Time   CRC-32   Name')
            print('--------  ------  ------- ---- ---------- ----- --------  ----')
            total = ctotal = 0
            for i in infos:
                total += i.file_size
                ctotal += i.compress_size
                pct = 0 if i.file_size == 0 else 100 - (i.compress_size * 100 // i.file_size)
                dt = '%04d-%02d-%02d %02d:%02d' % i.date_time[:5]
                print('%8d  %-6s %8d %3d%% %s %08x  %s' % (
                    i.file_size, method_name(i.compress_type), i.compress_size,
                    pct, dt, i.CRC & 0xffffffff, i.filename))
            print('--------  ------  ------- ---- ---------- ----- --------  ----')
            pct = 0 if total == 0 else 100 - (ctotal * 100 // total)
            print('%8d          %8d %3d%%                           %d files' % (
                total, ctotal, pct, len(infos)))
            return 0
        infos = z.infolist()
        if names:
            infos = [i for i in infos if i.filename in names]
        for i in infos:
            z.extract(i)
        return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
