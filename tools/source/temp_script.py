import json, re
from pathlib import Path
text = Path('temp_accounts.txt').read_text(encoding='utf-8')
lines = []
for raw in text.splitlines():
    raw = raw.strip()
    if not raw or not raw[0].isdigit():
        continue
    m = re.match(r"^(\d{5})\s+([AП]\s+)?(.+)$", raw)
    if not m:
        continue
    num, _, name = m.groups()
    lines.append({
        'number': num,
        'name_ru': '',
        'name_tj': name.strip(),
        'name_en': '',
        'desc_ru': '',
        'desc_tj': '',
        'desc_en': '',
        'isIslamic': False
    })
lines.sort(key=lambda x: x['number'])
out_path = Path('app/src/main/assets/accounts.json')
out_path.write_text(json.dumps(lines, ensure_ascii=False, indent=2), encoding='utf-8')
print(f'wrote {len(lines)} records')
