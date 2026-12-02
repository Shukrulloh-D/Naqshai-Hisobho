"""Parses the budget chart (НЯҲ) table of Фармоиши №173: «GFS Қисм Ҳисоб Зерҳисоб Ном».
Names wrap both above and below the number line, so each text-only line is attached to the
number line of its block: lines above an empty-named number row belong to it."""
import re, sys, json

ROW = re.compile(r'^\s*(?:\d{1,6}\s+)?(\d)\s+(\d{2})\s*(\d{3})\b\s*(.*)$')

def parse(path, start_marker='Зерқисми 3.1. Нақшаи ягонаи', end_marker='4.   Истифодаи Нақшаи'):
    lines = open(path, encoding='utf-8').read().split('\n')
    s = next(i for i, l in enumerate(lines) if start_marker in l and i > 1000)
    e = next(i for i, l in enumerate(lines) if end_marker in l and i > s)
    items = []  # [number, own_text, above[], below[]]
    pending = []
    for raw in lines[s + 1:e]:
        t = raw.strip()
        if not t or re.fullmatch(r'\(\d+\)', t) or t.startswith('Қисм '):
            continue
        m = ROW.match(raw)
        if m:
            num = m.group(1) + m.group(2) + m.group(3)
            own = m.group(4).strip()
            # Lines after an empty-named row that start in lower case finish that row's name.
            if items and not items[-1][1]:
                while pending and not pending[0][:1].isupper():
                    items[-1][3].append(pending.pop(0))
            if own:
                above = []
                if own[:1].islower():  # the name started above the number row
                    while pending and pending[-1][:1].islower():
                        above.insert(0, pending.pop())
                    if pending:
                        above.insert(0, pending.pop())
                if items:
                    items[-1][3].extend(pending)
                items.append([num, own, above, []])
            else:
                items.append([num, own, pending, []])
            pending = []
        else:
            pending.append(t)
    if pending and items:
        items[-1][3].extend(pending)
    out = []
    for num, own, above, below in items:
        name = ' '.join(above + ([own] if own else []) + below)
        out.append((num, re.sub(r'\s+', ' ', name).strip()))
    return out

if __name__ == '__main__':
    r = parse(sys.argv[1]); json.dump(r, open(sys.argv[2], 'w'), ensure_ascii=False, indent=0); print(len(r))
