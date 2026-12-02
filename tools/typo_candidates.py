"""Lists rare words that are one edit away from a much more frequent word (likely typos)."""
import json, re, sys, collections
path, lang = sys.argv[1], sys.argv[2]
d = json.load(open(path, encoding='utf-8'))
c = collections.Counter()
for x in d:
    t = x['name'][lang] + ' ' + x.get('desc', {}).get(lang, '')
    c.update(re.findall(r'[A-Za-zЀ-ӿ]+', t.lower()))
alpha = sorted(set(''.join(c)))
def edits1(w):
    s = [(w[:i], w[i:]) for i in range(len(w) + 1)]
    out = set()
    for a, b in s:
        if b: out.add(a + b[1:])
        if len(b) > 1: out.add(a + b[1] + b[0] + b[2:])
        for ch in alpha:
            if b: out.add(a + ch + b[1:])
            out.add(a + ch + b)
    return out
res = []
for w, n in c.items():
    if n > 2 or len(w) < 4: continue
    best = max(((c[e], e) for e in edits1(w) if c[e] >= max(5, 4 * n)), default=None)
    if best: res.append(f'{w}({n})->{best[1]}({best[0]})')
print(len(res)); print('  '.join(sorted(res)))
