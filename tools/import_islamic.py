"""Builds the chart of accounts for Islamic credit institutions from the official NBT register.

Sources (nbt.tj → «Нормативно-правовые акты НБТ по исламскому банковскому делу»; постановление
Правления НБТ №45 от 12.04.2018, Минюст №930 от 18.05.2018):
  tools/source/nbt/islamic/reestr_bs_iko_ru.pdf  – «Реестр балансовых счетов для ИКО» (RU)
  tools/source/nbt/islamic/fehrast_ht_tqi.pdf    – «Феҳрасти ҳисобҳои тавозунӣ барои ТҚИ» (TJ)
The register contains names only (no descriptions). English names are translations of the
official Russian ones (tools/source/nbt/islamic/translate_en.py + en_manual_*.tsv).

Structure: classes (X00000) contain groups; the document also has headings without their own
number (e.g. «Финансирование по таваррук») and repeats 404200 for every income sub-group. Such
headings are kept as grouping rows whose "number" is the range of their accounts (109289–109577).
Explicit "parent" numbers are stored because group numbers here do not nest by trailing zeros.

Usage: python3 tools/import_islamic.py app/src/main/assets/accounts.json
"""
import json, re, sys
from pathlib import Path

HERE = Path(__file__).parent
ISL = HERE / 'source' / 'nbt' / 'islamic'
sys.path.insert(0, str(HERE)); sys.path.insert(0, str(HERE / 'source' / 'nbt')); sys.path.insert(0, str(ISL))

import accounts_io  # noqa: E402
import fix_text  # noqa: E402
from import_nbt import sentence_case, tidy  # noqa: E402
from parse_plan_list import parse_list  # noqa: E402
from translate_en import translate  # noqa: E402

# Text in the wrong language inside the official Russian register.
RU_FIXES = {
    '101017': 'Наличность в других структурных подразделениях – иностранная валюта',
    '119501': 'Товары по мурабаха',
    '505133': 'Дисконт по ценным бумагам до срока погашения',
    '105207': 'Специальный фонд по срочным размещениям небанковских кредитных организаций, исламских '
              'микрофинансовых организаций и исламских небанковских кредитных организаций в Таджикистане '
              '– иностранная валюта',
}
# Numbering typos of the document: forward purchase/sale belong to group 900900 (cf. 901100 → 901101/901103).
RENUMBER_IN_GROUP = {('900900', '901901'): '900901', ('900900', '901903'): '900903'}
FINANCING_GROUP = '109000'


def is_caps(text):
    letters = [c for c in text if c.isalpha()]
    return bool(letters) and sum(c.isupper() for c in letters) / len(letters) > 0.8


def norm_ru(s):
    return re.sub(r'\s*[–-]\s*', ' – ', re.sub(r'\s+', ' ', s.strip())).lower()


def load_manual():
    out = {}
    for f in sorted(ISL.glob('en_manual_*.tsv')):
        for line in f.read_text(encoding='utf-8').splitlines():
            if line.strip():
                key, en = line.split('\t', 1)
                out[key] = en.strip()
    return out


def main(path):
    ru = parse_list(ISL / 'reestr_bs_iko_ru.txt')
    tj = parse_list(ISL / 'fehrast_ht_tqi.txt')
    assert [n for n, _ in ru] == [n for n, _ in tj], 'RU and TJ registers are not aligned'

    data = [x for x in accounts_io.load(path) if x['domain'] != 'islamic']
    known_en = {norm_ru(x['name']['ru']): x['name']['en'] for x in data if x['domain'] == 'credit'}
    manual = load_manual()
    en_by_ru, used = {}, set()
    for (n, r) in ru:
        key = n if n else 'H:' + r
        if key in used:  # a repeated number in the document is a different heading
            continue
        used.add(key)
        if key in manual:
            en_by_ru.setdefault(norm_ru(RU_FIXES.get(n, r)), manual[key])

    records, seen = [], set()
    cls = group = sub = None
    for (number, name_ru), (_, name_tj) in zip(ru, tj):
        name_ru = RU_FIXES.get(number, name_ru)
        heading = number is None or number in seen or number == '404200'
        if number and not heading:
            number = RENUMBER_IN_GROUP.get((group['number'] if group else None, number), number)
        rec = {
            'number': number, 'domain': 'islamic',
            'name': {'tj': sentence_case(tidy(fix_text.fix('tj', name_tj))),
                     'ru': sentence_case(tidy(fix_text.fix('ru', name_ru))),
                     'en': en_by_ru.get(norm_ru(name_ru)) or known_en.get(norm_ru(name_ru)) or translate(name_ru)},
        }
        if rec['name']['en'] is None:
            raise SystemExit(f'No English name for {number}: {name_ru}')
        rec['name']['en'] = sentence_case(rec['name']['en'])
        if heading:
            rec['number'] = None  # filled with the range of its accounts below
            if group and group['number'] == FINANCING_GROUP:
                rec['parent'] = group['number']; sub = rec
            else:
                rec['parent'] = cls['number']; group, sub = rec, None
        elif number[1:] == '00000':
            cls, group, sub = rec, None, None
        elif is_caps(name_ru) or number.endswith('000'):
            rec['parent'] = cls['number']; group, sub = rec, None
        else:
            parent = sub or group or cls
            rec['parent'] = parent  # resolved after ranges are known
        if number and not heading:
            seen.add(number)
        records.append(rec)

    # Headings get the range of the accounts under them.
    for i, rec in enumerate(records):
        if rec['number'] is None:
            nums = [r['number'] for r in records[i + 1:] if r.get('parent') is rec]
            rec['number'] = f'{nums[0]}–{nums[-1]}'
    for rec in records:
        if isinstance(rec.get('parent'), dict):
            rec['parent'] = rec['parent']['number']
        if rec.get('parent') is None:
            rec.pop('parent', None)

    numbers = [r['number'] for r in records]
    assert len(numbers) == len(set(numbers)), 'duplicate numbers'
    accounts_io.save(path, data + records)
    print('islamic records:', len(records), 'headings:', sum('–' in n for n in numbers))


if __name__ == '__main__':
    main(sys.argv[1])
