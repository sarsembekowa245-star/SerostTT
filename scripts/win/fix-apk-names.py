"""Find entries in an unpacked APK folder that Windows/git cannot handle,
rename them to a safe variant and record the mapping."""
import os

root = os.path.abspath('tiktok')
prefix = '\\\\?\\' + root
reserved = {'CON', 'PRN', 'AUX', 'NUL'} | {'COM%d' % i for i in range(1, 10)} | {'LPT%d' % i for i in range(1, 10)}
bad_chars = set('<>:"\\|?*')
renamed = []


def walk(path):
    for entry in os.scandir(path):
        yield entry
        if entry.is_dir(follow_symlinks=False):
            yield from walk(entry.path)


def is_bad(name):
    stem = name.split('.')[0].upper()
    return (name.endswith(('.', ' ')) or stem in reserved
            or any(c in bad_chars for c in name) or name in ('', '.', '..'))


for entry in walk(prefix):
    name = entry.name
    if not is_bad(name):
        continue
    safe = ''.join('_' if c in bad_chars else c for c in name.rstrip('. '))
    safe = (safe or 'unnamed') + '_renamed'
    target = os.path.join(os.path.dirname(entry.path), safe)
    os.rename(entry.path, target)
    rel = entry.path[len(prefix) + 1:].replace('\\', '/')
    renamed.append((rel, rel.rsplit('/', 1)[0] + '/' + safe if '/' in rel else safe))
    print('renamed', rel, '->', safe)

with open(os.path.join(prefix, 'RENAMED.txt'), 'w', encoding='utf-8') as f:
    f.write('# Файлы переименованы: Windows не поддерживает такие имена (точка/пробел в конце и т.п.)\n')
    for old, new in renamed:
        f.write('%s\t%s\n' % (old, new))
print('total renamed:', len(renamed))
