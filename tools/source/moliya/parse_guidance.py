"""Splits the methodical guidance of Order No. 41 (Замимаи №2 / Приложение №2) into texts per account.

* Paragraphs are rebuilt from the layout text: a paragraph starts with a first-line indent.
* A paragraph that starts with «Счет/Счета/Группа счетов NNNNN» (TJ «Ҳисоби/Ҳисобҳои/Гурӯҳи ҳисобҳои
  NNNNN») starts the text of that account, unless it jumps to an unrelated part of the chart
  (e.g. a remark about 66070 inside the 11500 section).
* Journal-entry tables are left out: their columns are misaligned already in the PDF.
"""
import re

HEAD = re.compile(r'^(?:Группа\s+сч[её]тов|Сч[её]т[аи]?|Гурӯҳи\s+ҳисобҳои|Ҳисобҳои|Ҳисоби)\s+(\d{5})(?!\s*[-–]\s*\d{5})(?!\s+(?:и|ва)\s+\d{5})')
TABLE_START = re.compile(r'(Содержание\s+операци|Мазмуни\s+амалиёт|Дебет\s+Кредит)', re.I)
TABLE_INTRO = re.compile(r'(Ниже приведен|ниже приведен|схем\w* (бухгалтерских )?проводок|дар поён|ҷадвал\w* .*навиштҳо|навиштҳои муҳосибӣ.*оварда)', re.I)


def paragraphs(lines):
    """Layout lines → paragraphs, skipping page numbers and journal-entry tables."""
    out, cur, in_table, blank_before = [], [], False, True
    for raw in lines:
        s = raw.replace('\f', '').rstrip()
        t = s.strip()
        if not t:
            blank_before = True
            continue
        if re.fullmatch(r'\d{1,3}', t):
            continue
        indent = len(s) - len(s.lstrip())
        starts_par = (3 <= indent <= 7 or (indent <= 10 and HEAD.match(t))) and t[:1].isupper() \
            and not re.search(r'\d{5}\s+\d{5}\s*$', t)
        if TABLE_START.search(t):
            if cur:
                out.append(' '.join(cur)); cur = []
            in_table = True
            continue
        if in_table:
            # A table ends at a normal paragraph that follows a blank line.
            if blank_before and starts_par and len(t) > 50:
                in_table = False
            else:
                blank_before = False
                continue
        if HEAD.match(t) and indent > 7 and re.search(r'»\.?$', t):  # centered group heading
            if cur:
                out.append(' '.join(cur)); cur = []
            out.append(t)
            blank_before = False
            continue
        if starts_par and cur:
            out.append(' '.join(cur)); cur = []
        cur.append(t)
        blank_before = False
    if cur:
        out.append(' '.join(cur))
    cleaned = []
    for p in out:
        p = re.sub(r'(\w)-\s+(\w)', r'\1\2', p)  # hyphenation at line breaks
        p = re.sub(r'\s+', ' ', p).strip()
        if TABLE_INTRO.search(p) and len(p) < 400:
            continue
        if len(p) < 120 and not HEAD.match(p) and not p.rstrip().endswith(('.', ':', ';')):
            continue  # section titles such as «Раздел I. Активы»
        cleaned.append(p)
    return cleaned


def split_by_account(pars, accounts, groups, first, aliases=None, allowed=None):
    """accounts: set of numbers; groups: ordered list of group numbers; returns {number: [paragraphs]}."""
    aliases = aliases or {}
    group_of = {}
    for n in sorted(accounts):
        g = max((x for x in groups if x <= n), default=groups[0])
        group_of[n] = g
    texts, current = {}, first
    for p in pars:
        m = HEAD.match(p)
        if m:
            n = aliases.get(m.group(1), m.group(1))
            if n in accounts and (allowed is None or n in allowed):
                gi, ci = groups.index(group_of[n]), groups.index(group_of[current])
                if ci <= gi <= ci + 2:
                    current = n
                    # A bare heading line («Группа счетов 10200 «…»») carries no text of its own.
                    if len(p) < 90 and not p.rstrip().endswith('.'):
                        continue
        texts.setdefault(current, []).append(p)
    return texts


def split_both(pars_tj, pars_ru, accounts, groups, first='10100', aliases_ru=None):
    """Splits both languages using only the account boundaries found in both of them."""
    tj = split_by_account(pars_tj, accounts, groups, first)
    ru = split_by_account(pars_ru, accounts, groups, first, aliases_ru)
    allowed = set(tj) & set(ru)
    while True:
        tj = split_by_account(pars_tj, accounts, groups, first, allowed=allowed)
        ru = split_by_account(pars_ru, accounts, groups, first, aliases_ru, allowed=allowed)
        common = set(tj) & set(ru)
        if common == allowed:
            return tj, ru
        allowed = common
