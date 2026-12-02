"""Chart of accounts for business entities from the Ministry of Finance.

Source: moliya.tj → «Баҳисобгирии муҳосибӣ» → Фармоиши Вазорати молия №41 аз 27.05.2011,
Замимаи №1 «Нақшаи ҳисобҳои баҳисобгирии муҳосибии фаъолияти молиявӣ-хоҷагии субъектҳои
хоҷагидорӣ» (TJ) and Приложение №1 «План счетов бухгалтерского учета финансово-хозяйственной
деятельности хозяйствующих субъектов» (RU), tools/source/moliya/f512.
Names are official; English names are translations (tools/source/moliya/business_en.tsv).
Sections of the document have no numbers and are stored as range headings (10100–10930).

Usage: python3 tools/import_business.py app/src/main/assets/accounts.json
"""
import re
import sys
from pathlib import Path

HERE = Path(__file__).parent
SRC = HERE / 'source' / 'moliya'
sys.path.insert(0, str(HERE)); sys.path.insert(0, str(SRC))
import accounts_io  # noqa: E402
import fix_text  # noqa: E402
import normalize_names  # noqa: E402
from import_nbt import sentence_case  # noqa: E402
from parse_business import parse  # noqa: E402

# Names broken across lines in the PDF (the start was printed on the previous row).
TJ_SPLIT = ('10590', 'Қарздории муассисон (иштирокчиён) аз рӯи саҳмҳо ба сармояи', '10600')
RU_SPLIT = ('44120', 'Прибыль (убыток) от изменения справедливой стоимости', '44130')


def repair(items, split):
    prev, head, nxt = split
    d = {k: i for i, (k, _) in enumerate(items)}
    i, j = d[prev], d[nxt]
    assert items[i][1].endswith(head), items[i]
    items[i] = (prev, items[i][1][: -len(head)].strip())
    items[j] = (nxt, f'{head} {items[j][1]}')
    return items


def clean(lang, text):
    text = normalize_names.normalize(lang, fix_text.fix(lang, text))
    text = sentence_case(text)
    text = re.sub(r'^(Қисми \d+\. )(\w)', lambda m: m.group(1) + m.group(2).upper(), text)
    return text[:1].upper() + text[1:]


def main(path):
    tj = repair(parse(SRC / 'f512.txt', 100, 404), TJ_SPLIT)
    ru = repair(parse(SRC / 'f512.txt', 4868, 5190), RU_SPLIT)
    assert [k for k, _ in tj] == [k for k, _ in ru]
    en = dict(line.split('\t', 1) for line in (SRC / 'business_en.tsv').read_text(encoding='utf-8').splitlines() if line)

    records, h1, h2, group = [], None, None, None
    for (kind, name_tj), (_, name_ru) in zip(tj, ru):
        key = name_ru if kind in ('H1', 'H2') else kind
        rec = {'number': None if kind in ('H1', 'H2') else kind, 'domain': 'business',
               'name': {'tj': clean('tj', name_tj), 'ru': clean('ru', name_ru), 'en': en[key].strip()}}
        if kind == 'H1':
            h1, h2, group = rec, None, None
        elif kind == 'H2':
            rec['parent'] = h1; h2, group = rec, None
        elif kind.endswith('0000'):  # 70000 — summary of income and expenses
            h1 = h2 = group = None
        elif kind.endswith('00'):
            rec['parent'] = h2 or h1; group = rec
        else:
            rec['parent'] = group
        records.append(rec)

    def accounts_under(head):
        out = []
        for r in records:
            p = r.get('parent')
            while isinstance(p, dict) and p is not head:
                p = p.get('parent')
            if p is head and r['number']:
                out.append(r['number'])
        return out
    for r in records:
        if r['number'] is None:
            nums = accounts_under(r)
            r['number'] = f'{nums[0]}–{nums[-1]}'
    for r in records:
        if isinstance(r.get('parent'), dict):
            r['parent'] = r['parent']['number']
        elif 'parent' in r and r['parent'] is None:
            del r['parent']

    data = [x for x in accounts_io.load(path) if x['domain'] != 'business']
    accounts_io.save(path, data + records)
    print('business records:', len(records))


if __name__ == '__main__':
    main(sys.argv[1])
