"""Generate the bounded Indonesian prediction list from Helium314 main_id.combined."""
import re
import sys
from pathlib import Path

terms = {}
source = Path(sys.argv[1])
for line in source.read_text(encoding='utf-8').splitlines():
    match = re.fullmatch(r' word=([a-z]{2,24}),f=([0-9]+)(?:,.*)?', line)
    if match:
        word, score = match.groups()
        terms[word] = max(terms.get(word, 0), int(score))
chosen = sorted(terms, key=lambda word: (-terms[word], word))[:15000]
Path('assets/iing_id_words.tsv').write_text(''.join(
    f'{word}\t{terms[word]}\n' for word in sorted(chosen)), encoding='utf-8')
