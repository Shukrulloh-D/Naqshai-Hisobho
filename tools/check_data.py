"""Quick data report mirroring DataQualityTest (python3 tools/check_data.py [file])."""
import json, re, sys, collections
path = sys.argv[1] if len(sys.argv) > 1 else 'app/src/main/assets/accounts.json'
d = json.load(open(path, encoding='utf-8'))
L = ('tj', 'ru', 'en')
p = collections.defaultdict(list)
keys = collections.Counter((x['domain'], x['number']) for x in d)
p['dup'] = [k for k, v in keys.items() if v > 1]
for x in d:
    k = x['domain'][0] + x['number']
    de = x.get('desc', {})
    for l in L:
        n = x['name'][l]; s = de.get(l, '')
        if not n: p['name_empty'].append(f'{k} {l}')
        if de and not s: p['desc_empty'].append(f'{k} {l}')
        for f, t in (('name', n), ('desc', s)):
            if t != t.strip() or '  ' in t or ' ,' in t or ' .' in t: p['tidy'].append(f'{k} {f}.{l}: {t[:80]}')
        if s and len(n) > 8 and s.lower().startswith(n.lower()) and s[len(n):].lstrip().startswith(('–', '-', '—')): p['prefix'].append(f'{k} {l}')
    if re.search('[Ѐ-ӿ]', x['name']['en'] + de.get('en', '')): p['en_cyr'].append(k)
    if re.search('[щыьцЩЫЬЦ]', x['name']['tj'] + de.get('tj', '')): p['tj_ru'].append(f"{k}: {x['name']['tj']} || {de.get('tj','')[:100]}")
for name, items in p.items():
    if items:
        print(f'== {name}: {len(items)}')
        for i in items[:int(sys.argv[2]) if len(sys.argv) > 2 else 8]: print('  ', i)
