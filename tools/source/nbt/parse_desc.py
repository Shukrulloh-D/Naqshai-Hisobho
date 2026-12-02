import re, json, sys
def parse(path):
    recs = {}; order = []; cur = None
    for line in open(path, encoding='utf-8'):
        s = line.rstrip('\n').replace('\f', '')
        m = re.match(r'^\s{0,4}(\d{5})\s+(\S.*)$', s)
        if m and cur and re.match(r'^[\d;,. )]', m.group(2)):
            recs[cur].append(m.group(1) + '; ' + m.group(2).lstrip('; '))  # number inside the previous text, e.g. "(б/с 30309; 30311)"
            continue
        if m:
            cur = m.group(1)
            if cur in recs:  # duplicated number in the document: keep both, mark
                cur = cur + '#2'
            recs[cur] = [m.group(2).strip()]; order.append(cur); continue
        t = s.strip()
        if cur and t and not re.fullmatch(r'\d{1,3}', t):
            recs[cur].append(t)
    out = {}
    for k in order:
        txt = ' '.join(recs[k])
        txt = re.sub(r'(\w)- (\w)', r'\1\2', txt)  # hyphenated line breaks
        out[k] = re.sub(r'\s+', ' ', txt).strip()
    return out
if __name__ == '__main__':
    d = parse(sys.argv[1]); json.dump(d, open(sys.argv[2], 'w'), ensure_ascii=False, indent=0)
    print(len(d), [k for k in d if '#' in k])
