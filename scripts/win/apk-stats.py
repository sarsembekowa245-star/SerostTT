import collections
import sys
import zipfile

apk = sys.argv[1]
z = zipfile.ZipFile(apk)
by_dir = collections.Counter()
count = collections.Counter()
for i in z.infolist():
    parts = i.filename.split('/')
    key = parts[0] if len(parts) == 1 else '/'.join(parts[:2]) if parts[0] in ('lib', 'assets', 'res', 'META-INF') else parts[0]
    if parts[0] == 'lib' and len(parts) > 2:
        key = 'lib/' + parts[1]
    by_dir[key] += i.compress_size
    count[key] += 1

print('total compressed: %.1f MB' % (sum(by_dir.values()) / 1048576))
for k, v in by_dir.most_common(15):
    print('%10.1f MB  %5d files  %s' % (v / 1048576, count[k], k))

print('\ntop 10 largest entries:')
for i in sorted(z.infolist(), key=lambda i: -i.compress_size)[:10]:
    print('%10.1f MB  %s' % (i.compress_size / 1048576, i.filename))

names = [i.filename for i in z.infolist()]
dups = [n for n, c in collections.Counter(names).items() if c > 1]
print('\nduplicate entries:', len(dups), dups[:5])
