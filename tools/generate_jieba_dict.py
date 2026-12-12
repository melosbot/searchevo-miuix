"""Rebuild the bundled dictionary from MIT-licensed Jieba. Not part of the Android build."""

import hashlib
from pathlib import Path
from urllib.request import urlopen

REVISION = "7cc7e70843843a4f4e10b2b3f364252f134b8054"
SOURCE = f"https://raw.githubusercontent.com/fxsjy/jieba/{REVISION}/jieba/dict.txt"
SHA256 = "739dfafe7474f68db670f5ea2027abdac15d39e4d66d54f2a4a0ebe1fd629d4e"
OUTPUT = Path(__file__).resolve().parents[1] / "app/src/main/assets/jieba_dict.txt"
WORD_LIMIT = 60_000  # JiebaSegmenter.ensureLoaded


def main():
    with urlopen(SOURCE, timeout=30) as response:
        data = response.read()
    if hashlib.sha256(data).hexdigest() != SHA256:
        raise SystemExit("Upstream dictionary checksum mismatch; local file left unchanged.")

    # Stable sort: preserve upstream order for words with the same frequency.
    lines = data.splitlines()
    lines.sort(key=lambda line: int(line.split(b" ")[1]), reverse=True)
    output = b"\n".join(lines[:WORD_LIMIT]) + b"\n"
    OUTPUT.write_bytes(output)
    print(f"{hashlib.sha256(output).hexdigest()}  {OUTPUT.name}")


if __name__ == "__main__":
    main()
