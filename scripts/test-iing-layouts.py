import pathlib
import xml.etree.ElementTree as ET

utility = ['½', '¼', '¾', '²', '³', 'left', 'up', 'down', 'right', 'config']
numeric = ET.parse('res/xml/numeric.xml').getroot()
assert [key.get('key0') for key in numeric[-1]] == utility
for mode in ('chat', 'termux'):
    root = ET.parse(f'srcs/layouts/latn_iing_{mode}.xml').getroot()
    rows = [[key.get('c') for key in row] for row in root]
    labels = [label for row in rows for label in row]
    required = list('abcdefghijklmnopqrstuvwxyz0123456789,.') + [
        'space', 'enter', 'switch_clipboard', 'switch_numeric'
    ]
    if mode == 'termux':
        required += ['left', 'right', 'up', 'down', 'config']
        assert rows[0][:5] == ['esc', 'tab', 'ctrl', 'alt', 'fn']
    else:
        assert len(rows) == 5
        assert not any(label in labels for label in utility)
        assert rows[0] == list('1234567890')
        assert all(float(row.get('height', '1')) >= 1.24 for row in root[1:4])
    for label in required:
        assert labels.count(label) == 1, (mode, label)
    assert root.get('embedded_number_row') == 'true'
    assert rows[0][0] == ('esc' if mode == 'termux' else '1')
wordlist = pathlib.Path('assets/iing_id_words.tsv').read_text().splitlines()
assert len(wordlist) == 15000 and wordlist == sorted(wordlist)
assert any(item.startswith('semangat\t') for item in wordlist)
print('PASS: main keys, utility submenu, enlarged chat rows, Termux and Indonesian lexicon')
