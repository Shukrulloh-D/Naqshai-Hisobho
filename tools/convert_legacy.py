"""One-off conversion of the legacy flat accounts.json into the new nested format.

Descriptions in the legacy file repeat the account name at the start ("Name - this account ...").
The app shows the name separately, so the repeated prefix is removed when it can be detected safely.
"""
import json, re, sys
from pathlib import Path

DASHES = str.maketrans({'–': '-', '—': '-', '‑': '-'})
BODY_START = {
    'tj': r'(Дар ин|Ин ҳисоб|Ин ҷо|Ҳисоби|Дар ҳисоб|Тавассути|Маблағ|Бақия|Ҳамаи|Ин гурӯҳ|Дар гурӯҳ)',
    'en': r'(This|this|Here|here|On this|on this|In this|in this|The balance|the balance|Reflects|reflects|Represents|represents|Records|records|Includes|includes)\b',
    'ru': r'(этот счет|этот счёт|на этом сч|здесь|данный счет|в этом сч|на данном сч|Этот счет|На этом сч|Здесь|Данный счет|по этому сч|по данному сч|счет пред|отражает)',
}

def clean(s):
    s = (s or '').replace(' ', ' ')
    s = re.sub(r'[ \t]+', ' ', s)
    s = re.sub(r'\s*\n\s*', '\n', s)
    return s.strip()

def strip_prefix(name, desc, lang):
    if not desc:
        return desc
    n = clean(name).lower().translate(DASHES)
    d = desc.lower().translate(DASHES)
    if d.rstrip('. ') == n.rstrip('. '):
        return ''  # description is just the name
    cut = None
    if n and d.startswith(n):
        cut = len(n)
    else:
        m = re.search(r'(^|\s[-–—:]?\s*)' + BODY_START[lang], desc[:400])
        if m and m.start() > 0:
            cut = m.start()
    if cut is None:
        return desc
    body = desc[cut:].lstrip(' -–—.:,;')
    if len(body) < 10:
        return desc
    return body[0].upper() + body[1:]

def main(src, dst):
    data = json.loads(Path(src).read_text(encoding='utf-8-sig'))
    out = []
    for x in data:
        domain = 'budget' if x.get('domain') == 'BUDGET' else 'credit'
        name = {l: clean(x.get('name_' + l)) for l in ('tj', 'ru', 'en')}
        desc = {l: strip_prefix(name[l], clean(x.get('desc_' + l)), l) for l in ('tj', 'ru', 'en')}
        rec = {'number': x['number'].strip(), 'domain': domain, 'name': name}
        if any(desc.values()):
            rec['desc'] = desc
        out.append(rec)
    Path(dst).write_text(json.dumps(out, ensure_ascii=False, indent=1) + '\n', encoding='utf-8')
    print('records', len(out))

if __name__ == '__main__':
    main(*sys.argv[1:3])
