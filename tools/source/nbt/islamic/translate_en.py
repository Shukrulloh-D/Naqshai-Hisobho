"""Russian → English names for the Islamic chart (no official English version exists).

Names are built from the official Russian ones: product (AAOIFI terminology), status modifiers,
counterparty and currency. Names identical to the conventional chart reuse its translations;
the rest come from the manual table in en_manual.tsv. Returns None for unknown patterns.
"""
import re

CUR = {'национальн': 'national currency', 'иностранн': 'foreign currency'}

ENTITY = [
    (r'коммерческ\w+ предприяти\w+', 'commercial enterprises'),
    (r'сельскохозяйственн\w+ предприяти\w+', 'agricultural enterprises'),
    (r'государственн\w+ предприяти\w+', 'state-owned enterprises'),
    (r'предпринимател\w+', 'entrepreneurs'),
    (r'физическ\w+ лиц\w*', 'individuals'),
    (r'юридическ\w+ лиц\w*', 'legal entities'),
    (r'лизингов\w+ компани\w+', 'leasing companies'),
]

PRODUCT = [
    (r'иджар\w* мунтахия биттамлик', 'ijarah muntahia bittamleek'),
    (r'мурабах\w* (?=мурабах)', ''),
    (r'иджар\w* мунтахия', 'ijarah muntahia bittamleek'),
    (r'мушарак\w* мутан[ао]кис\w*', 'diminishing musharakah'),
    (r'кард[- ]?(?:ул[- ])?хасан\w*', 'qard hasan'),
    (r'мурабах\w*', 'murabaha'),
    (r'таваррук\w*', 'tawarruq'),
    (r'иджар\w*', 'ijarah'),
    (r'мудараб\w*', 'mudarabah'),
    (r'мушарак\w*', 'musharakah'),
    (r'салам\w*', 'salam'),
    (r'истисн\w*', "istisna'a"),
    (r'аккредитив\w* под трастов\w+ документ\w*', 'letters of credit against trust receipts'),
    (r'местн\w+ аккредитив\w* под трастов\w+ документ\w*', 'domestic letters of credit against trust receipts'),
    (r'аккредитив\w*', 'letters of credit'),
    (r'ипотек\w*', 'mortgage'),
    (r'мунтахия биттамлик', 'ijarah muntahia bittamleek'),
]


def _currency(s):
    m = re.search(r'\s*(?:[–-]\s*|\bв\s+)(национальн|иностранн)\w* валют\w*\s*$', s)
    if not m:
        return s, None
    return s[:m.start()], CUR[m.group(1)]


def compose(ru):
    s, cur = _currency(ru.strip().lower())
    s = re.sub(r'\s+', ' ', s)
    head = None
    for pat, h in [
        (r'^специальный фонд (по )?', 'Special fund for {m}{p} financing{e}{x}'),
        (r'^доходы? от финансирования (по )?', 'Income from {m}{p} financing{e}{x}'),
        (r'^реструктуризованн\w+ финансировани\w+ (по )?', 'Restructured {m}{p} financing{e}{x}'),
        (r'^просроченн\w+ финансировани\w+ (по )?', 'Overdue {m}{p} financing{e}{x}'),
        (r'^финансировани\w+ (по )?', '{M}{p} financing{e}{x}'),
    ]:
        m = re.match(pat, s)
        if m:
            head, s = h, s[m.end():]
            break
    s = re.sub(r'\bфинансировани\w*\b', ' ', s)
    if head is None:
        return None
    mods = []
    for pat, word in [(r'реструктуризованн\w+', 'restructured'), (r'просроченн\w+', 'overdue')]:
        for mm in re.finditer(pat, s):
            mods.append((mm.start(), word))
        s = re.sub(pat, ' ', s)
    mods = [w for _, w in sorted(mods)]
    for word in ('restructured', 'overdue'):
        if head.lower().startswith(word) and word in mods:
            mods.remove(word)
    extra = []
    if re.search(r'в процессе судопроизводства', s):
        extra.append(' under litigation')
        s = s.replace('в процессе судопроизводства', ' ')
    other = bool(re.search(r'\b(прочи|друг)\w*\b', s))
    s = re.sub(r'\b(прочи|друг)\w*\b', ' ', s)
    product = None
    for pat, en in PRODUCT:
        mm = re.search(pat, s)
        if mm:
            product, s = en, s[:mm.start()] + ' ' + s[mm.end():]
            break
    entity = None
    for pat, en in ENTITY:
        mm = re.search(pat, s)
        if mm:
            entity, s = en, s[:mm.start()] + ' ' + s[mm.end():]
            break
    trust = re.search(r'под трастов\w+ документ\w*', s)
    if trust:
        s = s[:trust.start()] + s[trust.end():]
        product = (product or '') + ' against trust receipts'
    if product is None or s.strip(' ,'):
        return None  # something left untranslated
    if other:
        mods.insert(0, 'other')
    m_txt = ' '.join(mods) + (' ' if mods else '')
    e_txt = (' to ' + entity) if entity else ''
    if 'letters of credit' in product:
        lead = head.split('{')[0]  # "Special fund for ", "Income from ", "Restructured ", "Overdue ", ""
        lead = {'Restructured ': 'Restructured financing', 'Overdue ': 'Overdue financing', '': 'Financing'}.get(
            lead, lead + 'financing')
        out = f"{lead}{e_txt} under {m_txt}{product}{''.join(extra)}"
    else:
        out = head.format(m=m_txt, M=(m_txt[:1].upper() + m_txt[1:]) if m_txt else '', p=product,
                          e=e_txt, x=''.join(extra))
    out = out[0].upper() + out[1:]
    out = out.replace('financing to', 'financing to').replace('  ', ' ')
    return out + (' – ' + cur if cur else '')


ISSUER = [
    (r'^исламские сертификаты национального банка таджикистана', 'Islamic certificates of the National Bank of Tajikistan'),
    (r'^исламские ценные бумаги,? правительства таджикистана', 'Islamic securities of the Government of Tajikistan'),
    (r'^государственные казначейские исламские векселя таджикистана', 'Government Islamic treasury bills of Tajikistan'),
    (r'^исламские ценные бумаги,? государственных предприятий,?( выпущенные)?', 'Islamic securities issued by state-owned enterprises'),
    (r'^исламские ценные бумаги,? местного правительства,?( выпущенные)?', 'Islamic securities issued by local government'),
    (r'^исламские ценные бумаги,? государств ?[-–] ?членов стран снг,?( выпущенные)?', 'Islamic securities issued by CIS member states'),
    (r'^исламские ценные бумаги,? государств ?[-–] ?членов стран организаци\w+ экономического сотрудничества и развития \(оэср\),?( выпущенные)?', 'Islamic securities issued by OECD member states'),
    (r'^исламские ценные бумаги,? других государств,?( выпущенные)?', 'Islamic securities issued by other states'),
    (r'^исламские ценные бумаги,? выпущенные предприятиями на территории таджикистана', 'Islamic securities issued by enterprises in Tajikistan'),
    (r'^исламские ценные бумаги,? выпущенные предприятиями за пределами таджикистана', 'Islamic securities issued by enterprises outside Tajikistan'),
    (r'^исламские ценные бумаги,? выпущенные исламскими банками на территории таджикистана', 'Islamic securities issued by Islamic banks in Tajikistan'),
    (r'^исламские ценные бумаги,? выпущенные исламскими банками за пределами таджикистана', 'Islamic securities issued by Islamic banks outside Tajikistan'),
    (r'^исламские ценные бумаги,? небанковских кредитных организаций,?( выпущенные)?', 'Islamic securities issued by non-bank credit institutions'),
    (r'^исламские ценные бумаги,? заложенные под операции репо', 'Islamic securities pledged under repo operations'),
    (r'^акции государственных предприятий', 'Shares of state-owned enterprises'),
    (r'^акции банков на территории таджикистана,?', 'Shares of banks in Tajikistan'),
    (r'^акции банков за пределами таджикистана,?', 'Shares of banks outside Tajikistan'),
    (r'^акции небанковских кредитных организаций', 'Shares of non-bank credit institutions'),
    (r'^акции предприятий на территории таджикистана', 'Shares of enterprises in Tajikistan'),
    (r'^акции предприятий за пределами таджикистана', 'Shares of enterprises outside Tajikistan'),
    (r'^акции,? заложенные под операции репо', 'Shares pledged under repo operations'),
]
PURPOSE = [
    (r'для торговли$', 'held for trading'), (r'для продажи$', 'available for sale'),
    (r'со сроком погашения$', 'held to maturity'), (r'по амортизационной стоимости$', 'at amortized cost'),
    (r'по рсподд$', 'at fair value through other comprehensive income'),
    (r'по рсппу$', 'at fair value through profit or loss'),
    (r'для долгосрочных инвестиций$', 'held as long-term investments'),
]
COUNTERPARTY = [
    (r'небанковских кредитных организаций в таджикистане', 'non-bank credit institutions in Tajikistan'),
    (r'небанковских кредитных организаций за рубежом', 'non-bank credit institutions abroad'),
    (r'банков в таджикистане', 'banks in Tajikistan'), (r'банков за рубежом', 'banks abroad'),
]


def compose_securities(ru):
    s = re.sub(r'\s+', ' ', ru.strip().lower())
    for ppat, pen in PURPOSE:
        pm = re.search(r'\s*' + ppat, s)
        if not pm:
            continue
        base = s[:pm.start()].strip(' ,')
        for ipat, ien in ISSUER:
            if re.fullmatch(ipat, base):
                return f'{ien} {pen}'
    return None


def compose_interbank(ru):
    s, cur = _currency(re.sub(r'\s+', ' ', ru.strip().lower()))
    s = s.strip(' -–')
    heads = [
        (r'^специальный фонд по межбанковскому финансированию ', 'Special fund for interbank financing to {c}'),
        (r'^межбанковское финансирование ', 'Interbank financing to {c}'),
        (r'^специальный фонд по субординированному финансированию ', 'Special fund for subordinated financing to {c}'),
        (r'^субординированое финансирование ', 'Subordinated financing to {c}'),
        (r'^специальный фонд по срочным размещениям ', 'Special fund for time placements with {c}'),
    ]
    for hpat, tpl in heads:
        m = re.match(hpat, s)
        if not m:
            continue
        rest = s[m.end():]
        for cpat, cen in COUNTERPARTY:
            if re.fullmatch(cpat, rest):
                return tpl.format(c=cen) + (' – ' + cur if cur else '')
    return None


def translate(ru):
    return compose(ru) or compose_securities(ru) or compose_interbank(ru)
