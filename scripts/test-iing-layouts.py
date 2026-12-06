import pathlib
import xml.etree.ElementTree as ET

for mode in ('chat', 'termux'):
    root = ET.parse(f'srcs/layouts/latn_iing_{mode}.xml').getroot()
    rows = [[key.get('c') for key in row] for row in root]
    labels = [label for row in rows for label in row]
    for label in list('abcdefghijklmnopqrstuvwxyz0123456789,.') + [
        'left', 'right', 'up', 'down',
        'config', 'space', 'enter', 'switch_clipboard', 'switch_numeric'
    ]:
        assert labels.count(label) == 1, (mode, label)
    expected = ['esc', 'tab', 'ctrl', 'alt', 'fn'] if mode == 'termux' else ['½', '¼', '¾', '²', '³']
    assert rows[0 if mode == 'termux' else 1][:5] == expected
    assert root.get('embedded_number_row') == 'true'
    assert rows[0][0] == ('esc' if mode == 'termux' else '1')
wordlist = pathlib.Path('assets/iing_id_words.tsv').read_text().splitlines()
assert len(wordlist) == 15000 and wordlist == sorted(wordlist)
assert any(item.startswith('semangat\t') for item in wordlist)
print('PASS: keys and layout switching markers; Indonesian lexicon')
