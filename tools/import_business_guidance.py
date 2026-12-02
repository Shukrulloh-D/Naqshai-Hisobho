"""Descriptions for the business chart: the methodical guidance of Order No. 41 (Замимаи №2 / Приложение №2).

Source: tools/source/moliya/f512.txt (moliya.tj, Фармоиши Вазорати молия №41 аз 27.05.2011).
The Tajik and Russian texts are official and imported as published (only line breaks, hyphenation,
look-alike Latin letters and known typos are repaired). Journal-entry tables are left out.
There is no official English text: the app shows the Russian one with a note.

The two language versions are not literal translations of each other, so the text is attached
only at accounts whose own section exists in both versions; the rest of an account's section
stays with the group above it (the app shows the group text for accounts without their own).

Usage: python3 tools/import_business_guidance.py app/src/main/assets/accounts.json
"""
import re
import sys
from pathlib import Path

HERE = Path(__file__).parent
SRC = HERE / 'source' / 'moliya'
sys.path.insert(0, str(HERE)); sys.path.insert(0, str(SRC))
import accounts_io  # noqa: E402
import fix_text  # noqa: E402
from parse_guidance import paragraphs, split_both  # noqa: E402

# Line ranges of the guidance in f512.txt (TJ part ends before the Russian title page).
TJ_LINES = ('ҚИСМИ 1. ДОРОИҲО', 'МИНИСТЕРСТВО ФИНАНСОВ')
RU_START = re.compile(r'Раздел\s+I\.\s+Активы')
TRAILING_HEADING = re.compile(r'\s+(ГУР\w+ ҲИСОБҲОИ|ГРУППА СЧЕТОВ|ҚИСМИ \d|РАЗДЕЛ [IVX]+)\b.*$')
BARE_HEADING = re.compile(r'^(?:Группа счетов|Сч[её]т[аи]?|Гурӯҳи ҳисобҳои|Ҳисобҳои|Ҳисоби)\s+\d{5}\s+«[^»]*»\.?$')
# The guidance ends with a note on off-balance accounts, which are not part of the chart.
OFF_BALANCE = re.compile(r'\s*(Забалансовые счета|Ҳисобҳои ғайритавозунӣ)\s*$')
# «…категориям: 11210 Конҳои маъдан 11220 …» — lists of sub-accounts after a colon, one per line.
ITEM = r'\d{5} (?:«[^»]{2,120}»|[А-ЯЁҲҶҚҒӢӮ][^«\d]{2,80}?)'
LIST = re.compile(rf':\s*((?:{ITEM}\s*)+)$')


def split_list(p):
    m = LIST.search(p)
    if not m:
        return p
    items = re.findall(rf'{ITEM}(?=\s*\d{{5}} |\s*$)', m.group(1))
    return p[:m.start()] + ':\n' + '\n'.join(i.strip() for i in items)


def locate(lines):
    tj_start = next(i for i, l in enumerate(lines) if TJ_LINES[0] in l)
    tj_end = next(i for i in range(tj_start, len(lines)) if TJ_LINES[1] in lines[i])
    ru_start = next(i for i in range(tj_end, len(lines)) if RU_START.search(lines[i]))
    return lines[tj_start:tj_end], lines[ru_start:]


# Typos of the published text (the same words are spelled correctly elsewhere in it).
TYPOS = {
    'tj': {'(IАс S)': '(IAS)', 'принципи': 'принсипи', 'муқаррарорти': 'муқаррароти', 'альтернативҳои': 'алтернативаҳои'},
    'ru': {},
}


def text(lang, pars):
    out = []
    for p in pars:
        if OFF_BALANCE.search(p):
            out.append(text(lang, [OFF_BALANCE.sub('', p)]))
            break
        p = TRAILING_HEADING.sub('', p)
        if BARE_HEADING.match(p):
            continue
        p = fix_text.tidy(fix_text.replace_words(fix_text.fix_mixed_script(p),
                                                 fix_text.TJ_WORDS if lang == 'tj' else fix_text.RU_WORDS))
        for wrong, right in TYPOS[lang].items():
            p = p.replace(wrong, right)
        if lang == 'ru':
            # The Russian text still uses the old number of the summary account; the chart in the
            # same document (and the Tajik text) number it 70000.
            p = p.replace('77000', '70000')
        p = split_list(p)
        if p:
            out.append(p)
    return '\n\n'.join(out)


def main(path):
    data = accounts_io.load(path)
    business = [a for a in data if a['domain'] == 'business']
    numbers = {a['number'] for a in business if '–' not in a['number']}
    groups = sorted(n for n in numbers if n.endswith('00'))
    lines = (SRC / 'f512.txt').read_text(encoding='utf-8').split('\n')
    tj_lines, ru_lines = locate(lines)
    tj, ru = split_both(paragraphs(tj_lines), paragraphs(ru_lines), numbers, groups,
                        aliases_ru={'77000': '70000'})  # the Russian text keeps the old number 77000
    count = 0
    for a in business:
        a.pop('description', None)
        n = a['number']
        if n in tj and n in ru:
            a['desc'] = {'tj': text('tj', tj[n]), 'ru': text('ru', ru[n]), 'en': ''}
            count += 1
        else:
            a.pop('desc', None); a.pop('description', None)
    accounts_io.save(path, data)
    print('business descriptions:', count)


if __name__ == '__main__':
    main(sys.argv[1])
