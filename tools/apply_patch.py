"""Applies manual corrections: TSV lines `number<TAB>field<TAB>value` (field = name.xx / desc.xx, value "-" = empty).
Lines starting with "#" are comments. Only the credit chart is addressed (budget numbers have 6 digits)."""
import json, sys
from pathlib import Path

import accounts_io

def main(path, *patches):
    data = accounts_io.load(path)
    index = {(x['domain'], x['number']): x for x in data}
    n = 0
    for p in patches:
        for line in Path(p).read_text(encoding='utf-8').splitlines():
            if not line.strip() or line.startswith('#'):
                continue
            number, field, value = line.split('\t', 2)
            domain = 'credit' if len(number) == 5 else 'budget'
            rec = index[(domain, number)]
            group, lang = field.split('.')
            value = '' if value == '-' else value.strip()
            rec.setdefault(group, {'tj': '', 'ru': '', 'en': ''})[lang] = value
            n += 1
    for x in data:
        if 'desc' in x and not any(x['desc'].values()):
            del x['desc']
    accounts_io.save(path, data)
    print('patched fields:', n)

if __name__ == '__main__':
    main(*sys.argv[1:])
