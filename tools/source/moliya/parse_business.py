"""Parses the chart of accounts for business entities (Фармоиши №41, Замимаи №1) into an ordered
list of ('H1', name) sections, ('H2', name) sub-sections and (number, name) accounts."""
import re

def parse(path, start, end):
    lines = open(path, encoding='utf-8').read().split('\n')[start:end]
    out = []
    for raw in lines:
        s = raw.replace('\f', '')
        t = s.strip()
        if not t or re.fullmatch(r'\d{1,3}', t):
            continue
        indent = len(s) - len(s.lstrip())
        m = re.match(r'^\s*([1-9]\d{4})(?:\s+(\S.*))?$', s)
        if m:
            out.append([m.group(1), (m.group(2) or '').strip()]); continue
        if re.match(r'^(Қисми|Раздел)\s+\d', t):
            out.append(['H1', t]); continue
        if indent <= 6 and len(t) < 60 and not (out and out[-1][1] == '' ):
            out.append(['H2', t]); continue
        if out and out[-1][0] not in ('H1', 'H2'):
            out[-1][1] = (out[-1][1] + ' ' + t).strip()
    return [(k, re.sub(r'\s+', ' ', v).strip()) for k, v in out]
