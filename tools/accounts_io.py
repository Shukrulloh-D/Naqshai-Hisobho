"""Shared reader/writer for accounts.json: one record per line.

Charts are written in the order credit, budget, islamic. Credit and budget records are sorted by
number; the Islamic chart keeps the order of the official register (it has range headings)."""
import json
from pathlib import Path

RANK = {'credit': 0, 'budget': 1, 'islamic': 2, 'business': 3}

def load(path):
    return json.loads(Path(path).read_text(encoding='utf-8'))

def save(path, data):
    indexed = list(enumerate(data))
    indexed.sort(key=lambda p: (RANK[p[1]['domain']], p[0] if p[1]['domain'] in ('islamic', 'business') else p[1]['number']))
    lines = (json.dumps(x, ensure_ascii=False, separators=(',', ':')) for _, x in indexed)
    Path(path).write_text('[\n' + ',\n'.join(lines) + '\n]\n', encoding='utf-8')
