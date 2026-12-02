"""Sets the Tajik names of the budget chart to the official text of the Ministry of Finance.

Source: moliya.tj → «Баҳисобгирии муҳосибӣ» → Фармоиши Вазири молия №173 аз 26.01.2015
«Гурӯҳбандии даромад ва хароҷоти буҷети давлатӣ … Нақшаи ягонаи ҳисобҳои баҳисобгирии муҳосибӣ
дар ташкилоту муассисаҳои буҷетӣ ва хазинадорӣ» (tools/source/moliya/f515, Зерқисми 3.1).
The ministry publishes this chart in Tajik only; Russian and English names are translations.
Corrected: legacy-font letters (њ, ї, ѓ…), spelling typos, separators. The document repeats
212900 and has 213961 in group 2129xx; they are stored as 212960/212961 (cf. 211960/211961).

Usage: python3 tools/import_minfin.py app/src/main/assets/accounts.json
"""
import re
import sys
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE)); sys.path.insert(0, str(HERE / 'source' / 'moliya'))
import accounts_io  # noqa: E402
import fix_text  # noqa: E402
import normalize_names  # noqa: E402
from import_nbt import sentence_case  # noqa: E402
from parse_nyah import parse  # noqa: E402


def main(path):
    rows = parse(HERE / 'source' / 'moliya' / 'f515.txt')
    official, seen = {}, set()
    for number, name in rows:
        if number in seen and number == '212900':
            number = '212960'
        elif number == '213961':
            number = '212961'
        seen.add(number)
        official[number] = name
    data = accounts_io.load(path)
    budget = {x['number']: x for x in data if x['domain'] == 'budget'}
    assert set(official) == set(budget), sorted(set(official) ^ set(budget))
    changed = 0
    for number, rec in budget.items():
        # Russian glosses in brackets, e.g. «(Штрафы, пени, неустойки)», are not part of the Tajik name.
        name = re.sub(r'\s*\([^()]*[щыьцЩЫЬЦ][^()]*\)', '', official[number])
        tj = normalize_names.normalize('tj', fix_text.fix('tj', name))
        tj = sentence_case(tj) if not tj.startswith('Қисми') else tj
        if tj != rec['name']['tj']:
            rec['name']['tj'] = tj
            changed += 1
    accounts_io.save(path, data)
    print('budget tj names updated:', changed)


if __name__ == '__main__':
    main(sys.argv[1])
