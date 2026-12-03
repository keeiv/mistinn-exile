"""The other two Chinese from Taiwan's: zh_cn (simplified, mainland usage) and zh_hk (Hong Kong forms), both from zh_tw.

Taiwan Chinese is the one written by hand. These two start from it through OpenCC's tables and are then read over: what
the reading changes is kept in config/lang/zh_cn_fixes.json and zh_hk_fixes.json (a whole line, by its key), and
applied after the conversion, so running this again never undoes a correction.

needs: pip install opencc-python-reimplemented
usage: python config/lang/derive_chinese.py
"""
import json
import os
from pathlib import Path

import opencc

HERE = Path(__file__).resolve().parent
LANG = HERE.parents[1] / "src/main/resources/assets/mistinn/lang"
TABLES = Path(os.path.dirname(opencc.__file__)) / "dictionary"


def table(*names):
    out = {}
    for name in names:
        for line in (TABLES / name).read_text(encoding="utf-8").splitlines():
            if "\t" in line:
                key, values = line.split("\t", 1)
                out.setdefault(key, values.split(" ")[0])
    return out


def longest(text, words):
    """Longest match first, left to right, as OpenCC does."""
    most = max(len(k) for k in words)
    out = []
    i = 0
    while i < len(text):
        for n in range(min(most, len(text) - i), 0, -1):
            piece = text[i:i + n]
            if piece in words:
                out.append(words[piece])
                i += n
                break
        else:
            out.append(text[i])
            i += 1
    return "".join(out)


# Taiwan's forms back to OpenCC's standard traditional, then Hong Kong's forms; the words stay Taiwan's (OpenCC's word
# tables lead to the mainland's, 交互 for 互動, which Hong Kong does not say)
TW_FORMS = table("TWVariantsRevPhrases.txt", "TWVariantsRev.txt")
HK_FORMS = table("HKVariantsPhrases.txt", "HKVariants.txt")


def hong_kong(text):
    return longest(longest(text, TW_FORMS), HK_FORMS)


MAINLAND = opencc.OpenCC("tw2sp")
TIDY = opencc.OpenCC("t2s")
# the mainland's quotation marks
QUOTES = str.maketrans({"「": "“", "」": "”", "『": "‘", "』": "’"})


# words the mainland's tables would trade for computer words, which here are the world's own: 晶片 is cut from lattice
# crystal (not a 芯片), a hub's 核心 is its heart (not a 内核), 物件 are things (not 对象), and a game's 模組 is a 模组
KEEP = ("晶片", "核心", "物件", "模組")


def simplified(text):
    # 鍊 here is always a chain (refining is written 煉), which OpenCC reads as 炼; 鏈 comes out 链
    text = text.replace("鍊", "鏈")
    held = []
    for i, word in enumerate(KEEP):
        if word in text:
            text = text.replace(word, f"{i}")
            held.append((i, TIDY.convert(word)))
    out = TIDY.convert(MAINLAND.convert(text))
    for i, word in held:
        out = out.replace(f"{i}", word)
    # a traditional form the word tables let through (擡), and the animal's 牠, which the mainland writes 它
    return out.replace("擡", "抬").replace("牠", "它").translate(QUOTES)


def write(code, lines):
    text = "{\n" + ",\n".join(f"  {json.dumps(k, ensure_ascii=False)}: {json.dumps(v, ensure_ascii=False)}" for k, v in lines.items()) + "\n}\n"
    (LANG / f"{code}.json").write_text(text, encoding="utf-8", newline="\n")


def derive(code, convert):
    tw = json.loads((LANG / "zh_tw.json").read_text(encoding="utf-8"))
    fixes_path = HERE / f"{code}_fixes.json"
    fixes = json.loads(fixes_path.read_text(encoding="utf-8")) if fixes_path.exists() else {}
    lines = {key: fixes.get(key, convert(value)) for key, value in tw.items()}
    write(code, lines)
    stale = sorted(set(fixes) - set(tw))
    return len(lines), stale


def differences():
    """Where zh_cn.json or zh_hk.json is not what zh_tw.json (and the corrections) make."""
    tw = json.loads((LANG / "zh_tw.json").read_text(encoding="utf-8"))
    problems = []
    for code, convert in (("zh_cn", simplified), ("zh_hk", hong_kong)):
        path = LANG / f"{code}.json"
        if not path.exists():
            continue
        have = json.loads(path.read_text(encoding="utf-8"))
        fixes_path = HERE / f"{code}_fixes.json"
        fixes = json.loads(fixes_path.read_text(encoding="utf-8")) if fixes_path.exists() else {}
        for key, value in tw.items():
            want = fixes.get(key, convert(value))
            if have.get(key) != want:
                problems.append(f"{key}: {code}.json is not what zh_tw.json makes of it. {code} is written from zh_tw: change zh_tw.json "
                                f"(or the correction in config/lang/{code}_fixes.json) and run python config/lang/derive_chinese.py.")
    return problems


if __name__ == "__main__":
    for code, convert in (("zh_cn", simplified), ("zh_hk", hong_kong)):
        count, stale = derive(code, convert)
        print(f"{code}: {count} lines" + (f"; fixes for keys zh_tw no longer has: {', '.join(stale)}" if stale else ""))
