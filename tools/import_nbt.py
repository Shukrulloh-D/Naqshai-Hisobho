"""Rebuilds the credit-institution chart from the official NBT documents (tools/source/nbt).

Sources (nbt.tj → Нормативные акты, редакция от 08.11.2017, постановление №149):
  plan_sch_fehrist_08_11_17_ru.pdf / pln_sch_fehrist_tj.pdf  – chart of accounts (RU / TJ)
  plan_sch_tavs_08_11_17_ru.pdf / plan_sch_tavs_08_11_17_tj.pdf – account descriptions (RU / TJ)
  plan_sch_en.pdf – English chart (2012 edition, names only; used as a reference, not imported:
    it predates the 2017 amendments and contains mistranslations such as "PL on loans")

Only technical defects are corrected: the Tajik legacy font (ц/к/ж instead of ҳ/ӣ/ё), the Russian
"ж" in place of "ё", ALL-CAPS group headings, the account name repeated at the start of each
description, line-break hyphenation and obvious typos. The wording itself is the official one.
English descriptions have no official source and remain translations of the official Russian text.

Usage: python3 tools/import_nbt.py app/src/main/assets/accounts.json
"""
import collections, json, re, sys
from pathlib import Path

HERE = Path(__file__).parent
NBT = HERE / 'source' / 'nbt'
sys.path.insert(0, str(NBT))
sys.path.insert(0, str(HERE))

import accounts_io  # noqa: E402
from parse_desc import parse as parse_desc  # noqa: E402
from parse_plan import parse as parse_plan  # noqa: E402
from tj_decode import build_vocab, decode  # noqa: E402
import fix_text  # noqa: E402
import fix_descriptions  # noqa: E402

ABBR = {'НБТ', 'РТ', 'СНГ', 'ОЭСР', 'СДР', 'РЕПО', 'СПОТ', 'СВОП', 'БМТ', 'ИДМ', 'ТҲИТ', 'ҶТ', 'ААИ', 'ФСЗН', 'ФҲИА',
        'NBT', 'RT', 'CIS', 'OECD', 'SDR', 'REPO', 'SPOT', 'SWAP', 'VAT', 'MFO'}


def sentence_case(s):
    """"НАЛИЧНОСТЬ И ПРОЧИЕ ДОКУМЕНТЫ НБТ" → "Наличность и прочие документы НБТ"."""
    letters = [c for c in s if c.isalpha()]
    if not letters or sum(c.isupper() for c in letters) / len(letters) < 0.8:
        return s
    out = []
    for w in re.split(r'(\W+)', s):
        out.append(w if w in ABBR else w.lower())
    s = ''.join(out)
    return s[:1].upper() + s[1:]


def fix_ru_yo(text, vocab):
    """The Russian PDF has "ж" where "ё" was typed: "счжта" → "счета"."""
    def sub(m):
        w = m.group(0)
        if 'ж' not in w.lower() or vocab.get(w.lower()):
            return w
        cand = re.sub('ж', 'е', w)
        cand = re.sub('Ж', 'Е', cand)
        return cand if vocab.get(cand.lower()) else w
    return re.sub(r'[А-Яа-яЁё]+', sub, text)


def tidy(s):
    s = s.replace(' ', ' ')
    s = re.sub(r'\s+', ' ', s)
    s = re.sub(r'\s+([,.;:)])', r'\1', s)
    s = re.sub(r'\(\s+', '(', s)
    s = re.sub(r'\s*-\s*$', '', s)
    return s.strip()


def strip_name(desc, name):
    """Removes "<name> – " from the start of an official description."""
    norm = lambda t: re.sub(r'[\s\-–—]+', ' ', t.lower()).strip()
    n, d = norm(name), desc
    # walk the description until its normalized prefix covers the name
    acc = ''
    for i, ch in enumerate(d):
        acc = norm(d[:i + 1])
        if len(acc) >= len(n):
            break
    if acc.startswith(n[:max(8, len(n) - 3)]):
        rest = d[i + 1:]
        rest = re.sub(r'^[\s\-–—:.]+', '', rest)
        if len(rest) > 10:
            return rest[:1].upper() + rest[1:]
    m = re.search(r'\s[-–—]\s*(?=(этот|на этом|здесь|в этом|данный|ин ҳисоб|дар ин|дар ҳисоб|ин ҷо|дар ин ҷо)\b)', d, re.I)
    if m and m.start() < len(name) + 40:
        rest = d[m.end():]
        return rest[:1].upper() + rest[1:]
    return desc


def main(path):
    data = accounts_io.load(path)
    credit = {x['number']: x for x in data if x['domain'] == 'credit'}

    plan_ru = parse_plan(NBT / 'plan_sch_fehrist_08_11_17_ru.txt')
    plan_tj = parse_plan(NBT / 'pln_sch_fehrist_tj.txt')
    desc_ru = parse_desc(NBT / 'plan_sch_tavs_08_11_17_ru.txt')
    desc_tj = parse_desc(NBT / 'plan_sch_tavs_08_11_17_tj.txt')
    if '17545#2' in desc_ru:  # the document repeats 17545; the second entry is the complete one
        desc_ru['17545'] = desc_ru.pop('17545#2')

    assert set(plan_ru) == set(credit), (sorted(set(plan_ru) ^ set(credit)))

    vocab_tj = build_vocab(x['name']['tj'] + ' ' + x.get('desc', {}).get('tj', '') for x in data)
    vocab_ru = build_vocab(x['name']['ru'] + ' ' + x.get('desc', {}).get('ru', '') for x in data)
    for t in list(plan_ru.values()) + list(desc_ru.values()):
        vocab_ru.update(w.lower() for w in re.findall(r'[а-яё]+', t.lower()) if 'ж' not in w)

    stats = collections.Counter()
    for number, rec in credit.items():
        name_ru = sentence_case(tidy(fix_ru_yo(plan_ru[number], vocab_ru)))
        name_tj = sentence_case(tidy(decode(plan_tj[number], vocab_tj)))
        rec['name']['ru'] = fix_descriptions.apply([], fix_text.fix('ru', name_ru))
        rec['name']['tj'] = fix_descriptions.apply(fix_descriptions.TJ, fix_text.fix('tj', name_tj))

        desc = rec.setdefault('desc', {'tj': '', 'ru': '', 'en': ''})
        if number in desc_ru:
            ru = strip_name(tidy(fix_ru_yo(desc_ru[number], vocab_ru)), plan_ru[number])
            ru = '' if ru.lower().rstrip('.') == name_ru.lower().rstrip('.') else ru
            desc['ru'] = fix_descriptions.apply(fix_descriptions.RU, fix_text.fix('ru', ru))
            stats['ru official'] += 1
        if number in desc_tj:
            raw = decode(desc_tj[number], vocab_tj)
            tj = strip_name(tidy(raw), decode(plan_tj[number], vocab_tj))
            tj = '' if tj.lower().rstrip('.') == name_tj.lower().rstrip('.') else tj
            desc['tj'] = fix_descriptions.apply(fix_descriptions.TJ, fix_text.fix('tj', tj))
            stats['tj official'] += 1
        if not any(desc.values()):
            del rec['desc']

    accounts_io.save(path, data)
    print(dict(stats))


if __name__ == '__main__':
    main(sys.argv[1])
