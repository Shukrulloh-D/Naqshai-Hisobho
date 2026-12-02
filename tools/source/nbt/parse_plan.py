import re, sys, json
def parse(path):
    """number -> name from a layout-extracted chart; continuation lines are joined."""
    out = {}; cur = None
    for line in open(path, encoding='utf-8'):
        s = line.rstrip('\n')
        m = re.match(r'^\f?\s{0,8}(\d{5,6})\s+(\S.*)$', s)
        if m:
            cur = m.group(1); out[cur] = m.group(2).strip(); continue
        t = s.strip()
        if cur and t and not re.match(r'^\d+$', t) and len(s) - len(s.lstrip()) >= 5 and len(t) < 90:
            out[cur] += ' ' + t
        elif not t:
            cur = cur  # blank lines keep current (page breaks)
    return {k: re.sub(r'\s+', ' ', v).strip() for k, v in out.items()}
if __name__ == '__main__':
    d = parse(sys.argv[1]); json.dump(d, open(sys.argv[2], 'w'), ensure_ascii=False, indent=0); print(len(d))
