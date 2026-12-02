import re

def _upper_ratio(t):
    letters = [c for c in t if c.isalpha()]
    return sum(c.isupper() for c in letters) / len(letters) if letters else 0

def parse_list(path):
    """[(number, name)] in document order, keeping duplicated numbers.

    Continuation lines are joined to the current name. An ALL-CAPS line that follows a
    normal-case name is an unnumbered sub-heading of the document; it is returned as
    (None, heading) so the caller can use it for grouping.
    """
    out = []
    state = None  # 'account' | 'heading'
    for line in open(path, encoding='utf-8'):
        s = line.rstrip('\n').replace('\f', '')
        m = re.match(r'^\s{0,8}(\d{6})(?:/\d+)?\s+(\S.*)$', s)
        if m:
            out.append([m.group(1), m.group(2).strip()]); state = 'account'; continue
        t = s.strip()
        if not out or not t or re.fullmatch(r'\d+', t):
            continue
        prev_upper = _upper_ratio(out[-1][1]) > 0.8
        if _upper_ratio(t) > 0.8 and len(t.split()) >= 3 and not t.startswith('(') and state == 'account' and not prev_upper:
            out.append([None, t]); state = 'heading'; continue
        if len(s) - len(s.lstrip()) >= 5 or state == 'heading':
            out[-1][1] += ' ' + t
    return [(n, re.sub(r'\s+', ' ', v).strip()) for n, v in out]
