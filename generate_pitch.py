"""From repository root: python -m pip install unidic-lite==1.0.8 mecab-python3==1.0.10
Then python generate_pitch.py. Dictionary is used offline only, never shipped in full.
"""
from collections import Counter
from pathlib import Path
import csv
import MeCab
import unidic_lite

source = Path('app/src/main/res/raw/lessons.txt')
out = Path('app/src/main/res/raw/pitches.txt')
tagger = MeCab.Tagger('-d "' + unidic_lite.DICDIR + '"')
words = Counter()
for row in source.read_text(encoding='utf8').splitlines():
    f = row.split('|')
    for i in {11:[4],19:[4,8],35:[4,8,19,22,27,30]}[len(f)]:
        words[(f[i],f[i+1])] += 1

def match(word, reading):
    lattice = MeCab.Lattice()
    lattice.set_sentence(word)
    lattice.add_request_type(MeCab.MECAB_ALL_MORPHS)
    tagger.parse(lattice)
    node = lattice.begin_nodes(0)
    matches = set()
    kana = ''.join(chr(ord(c)+96) if 'ぁ' <= c <= 'ゖ' else c for c in reading)
    while node:
        f = next(csv.reader([node.feature]))
        if (node.surface == word and len(f) >= 26 and f[8] == word and f[17] == kana
                and f[10] == word and f[18] == kana and f[1] != '固有名詞'
                and f[0] in ('名詞','動詞','形容詞','形状詞','副詞','連体詞','感動詞')
                and f[5] in ('*','終止形-一般') and not f[4].startswith('文語')):
            matches.add((f[0]=='名詞',f[23]))
        node = node.bnext
    if len(matches) != 1:
        return None
    noun, patterns = matches.pop()
    mora = sum(ch not in 'ゃゅょぁぃぅぇぉゎ' for ch in reading)
    if not all(n.isdecimal() and int(n)<=mora for n in patterns.split(',')):
        return None
    return '|'.join((word,reading,'N' if noun else '-',patterns))

pairs = set(words) | {(w,'はし') for w in '箸橋端'}
lines = {pair: match(*pair) for pair in sorted(pairs)}
out.parent.mkdir(parents=True,exist_ok=True)
license_text = (Path(unidic_lite.DICDIR)/'BSD').read_text(encoding='utf8').strip()
out.write_text(license_text+'\n---\n'+'\n'.join(filter(None,lines.values()))+'\n',encoding='utf8')
print('Examples',sum(n for pair,n in words.items() if lines[pair]),'/',sum(words.values()))
print('Distinct',sum(bool(lines[p]) for p in words),'/', len(words))
print('Total rows including demo',sum(bool(x) for x in lines.values()))
