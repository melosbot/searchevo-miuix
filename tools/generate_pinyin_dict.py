"""Generate the offline search index from the MIT-licensed pypinyin wheel (no install)."""

from collections import defaultdict
from hashlib import sha256
from io import BytesIO
import json
from pathlib import Path
from unicodedata import normalize
from urllib.request import urlopen
from zipfile import ZipFile

SOURCE = ("https://files.pythonhosted.org/packages/56/b3/"
          "22faa9366922669d356cb01edf1daae4d7bc8cdbe9738c4e3c8d6eb6bc03/"
          "pypinyin-0.56.0-py2.py3-none-any.whl")
SHA256 = "6b7d286e06e362ad8a099112e0b53ab0159fb9e6239940f50b27b2873eba24fa"
MAIN = Path(__file__).resolve().parents[1] / "app/src/main"


def plain(syllable):
    return ''.join(c for c in normalize('NFD', syllable.lower()) if 'a' <= c <= 'z')


def main():
    with urlopen(SOURCE, timeout=30) as response:
        data = response.read()
    if sha256(data).hexdigest() != SHA256:
        raise SystemExit("Upstream pypinyin checksum mismatch")
    with ZipFile(BytesIO(data)) as wheel:
        characters = json.loads(wheel.read('pypinyin/pinyin_dict.json'))
        phrases = json.loads(wheel.read('pypinyin/phrases_dict.json'))
        license_text = wheel.read('pypinyin-0.56.0.dist-info/licenses/LICENSE.txt')

    # Store each syllable once and only retain phrases that change the default reading.
    defaults = {chr(int(code)): plain(value.split(',')[0]) for code, value in characters.items()
                if 0x3400 <= int(code) <= 0x9fff}
    groups = defaultdict(list)
    for char, syllable in defaults.items():
        groups[syllable].append(char)
    lines = [f"{py} {''.join(sorted(chars))}" for py, chars in sorted(groups.items())]
    for word in sorted(phrases, key=lambda s: (-len(s), s)):
        readings = [plain(options[0]) for options in phrases[word]]
        if len(word) == len(readings) and all(c in defaults for c in word):
            if readings != [defaults[c] for c in word]:
                lines.append(f"{word} {''.join(readings)} {''.join(p[0] for p in readings)}")

    output = MAIN / 'resources/searchevo/pinyin.txt'
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_bytes(('\n'.join(lines) + '\n').encode())
    (MAIN / 'assets/licenses/pypinyin.txt').write_bytes(license_text)
    print(f"{len(defaults)} characters, {len(lines) - len(groups)} phrase overrides, {output.stat().st_size} bytes")


if __name__ == '__main__':
    main()
