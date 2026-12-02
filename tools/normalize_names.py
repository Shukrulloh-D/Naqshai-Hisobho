"""Style normalization for account names (idempotent): consistent separators and Tajik spelling."""
import json, re, sys
from pathlib import Path

import accounts_io

# Spelling and typing errors only; the wording of the official documents is kept.
TJ_WORDS = [
    (r'\bҚоғаз', 'Коғаз'), (r'\bқоғаз', 'коғаз'),
    (r'\bгайри', 'ғайри'), (r'\bГайри', 'Ғайри'),
    (r'\bУҳдадор', 'Ӯҳдадор'), (r'\bуҳдадор', 'ӯҳдадор'),
    (r'\bкумак', 'кӯмак'), (r'\bКумак', 'Кӯмак'),
    (r'\bаз руи\b', 'аз рӯи'),
    (r'\bтагйиротхо\b', 'тағйиротҳо'), (r'\bтағйиротх\b', 'тағйиротҳо'), (r'\bтағйиротҳодар\b', 'тағйиротҳо дар'),
    (r'\bбюдҷетӣ\b', 'буҷетӣ'), (r'\bхолдингӣ\b', 'ҳолдингӣ'),
    (r'\bЕвро\b', 'евро'), (r'\bEвро\b', 'евро'), (r'ҲЯХ- и\b', 'ҲЯХ-и'),
    (r'\bбоасъори\b', 'бо асъори'), (r'\bиҷтимои\b', 'иҷтимоӣ'), (r'\bдастгохи\b', 'дастгоҳи'),
    (r'\bмаблаггузор', 'маблағгузор'), (r'\bасъои\b', 'асъори'),
    (r'(ҷамъшуда|нотамом|сармоягузоришуда)-(?=\S)', r'\1 – '),
    (r'\bКисми\b', 'Қисми'),
]

def norm_dashes(s):
    # Any dash with whitespace on at least one side is a separator: " – ".
    s = re.sub(r'\s+[-–—]\s*|\s*[-–—]\s+', ' – ', s)
    return s

def norm_commas(s):
    return re.sub(r',(?=[^\s\d])', ', ', s)

def lower_after_dash(s):
    # "X – Воситаҳои" → "X – воситаҳои" (keep abbreviations like ҲЯХ, БҶ, ААИ)
    def sub(m):
        w = m.group(1)
        return ' – ' + (w[0].lower() + w[1:] if not (len(w) > 1 and w[1].isupper()) else w)
    return re.sub(r' – (\w+)', sub, s)

def tidy(s):
    s = re.sub(r'\s{2,}', ' ', s).strip()
    return s.rstrip('.') if not s.endswith('т.п.') else s

def normalize(lang, s):
    s = norm_dashes(s)
    if lang == 'tj':
        for pat, rep in TJ_WORDS:
            s = re.sub(pat, rep, s)
        s = norm_dashes(s)
        s = lower_after_dash(s)
    s = norm_commas(s)
    return tidy(s)

def main(path):
    data = accounts_io.load(path)
    n = 0
    for x in data:
        for lang, v in x['name'].items():
            new = normalize(lang, v)
            if new != v:
                x['name'][lang] = new; n += 1
    accounts_io.save(path, data)
    print('names normalized:', n)

if __name__ == '__main__':
    main(sys.argv[1])
