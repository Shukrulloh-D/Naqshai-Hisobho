"""Decodes Tajik text extracted from NBT PDFs typed with a legacy font:
ц→ҳ (always), and ambiguous к→ӣ / ж→ё resolved with a vocabulary of known Tajik words."""
import itertools, json, re, collections

KEEP_FINAL_K = ('нок', 'бонк', 'чек', 'як', 'мак', 'рок', 'лок', 'ҷск', 'нк', 'тик', 'лик', 'дак', 'шк', 'ук', 'ок')

def build_vocab(texts):
    c = collections.Counter()
    for t in texts:
        c.update(w.lower() for w in re.findall(r'[\wЀ-ӿ]+', t))
    return c

def decode_word(w, vocab):
    w = w.replace('ц', 'ҳ').replace('Ц', 'Ҳ')
    pos = [i for i, ch in enumerate(w) if ch in 'кКжЖ']
    if not pos:
        return w
    best = None
    if len(pos) <= 6:
        for mask in itertools.product((0, 1), repeat=len(pos)):
            chars = list(w)
            for flag, i in zip(mask, pos):
                if flag:
                    chars[i] = {'к': 'ӣ', 'К': 'Ӣ', 'ж': 'ё', 'Ж': 'Ё'}[chars[i]]
            cand = ''.join(chars)
            f = vocab.get(cand.lower(), 0)
            if f and (best is None or f > best[0]):
                best = (f, cand)
    if best:
        return best[1]
    # Heuristics for words the vocabulary does not know.
    chars = list(w)
    for i in pos:
        ch = chars[i]
        if ch in 'жЖ':
            chars[i] = 'ё' if ch == 'ж' else 'Ё'
        elif i == len(w) - 1 and not w.lower().endswith(KEEP_FINAL_K) or (i == len(w) - 1 and w.lower().endswith('кк')):
            chars[i] = 'ӣ' if ch == 'к' else 'Ӣ'
    return ''.join(chars)

def decode(text, vocab):
    return re.sub(r'[\wЀ-ӿ]+', lambda m: decode_word(m.group(0), vocab), text)
