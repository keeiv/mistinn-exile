"""The other two Chinese from Taiwan's: zh_cn (simplified, mainland usage) and zh_hk (Hong Kong forms), both from zh_tw.

Taiwan Chinese is the one written by hand. These two start from it through OpenCC's tables and are then read over: what
the reading changes is kept in config/lang/zh_cn_fixes.json and zh_hk_fixes.json (a whole line, by its key), and
applied after the conversion, so running this again never undoes a correction. The game's own names for things
(獄髓, 終界使者, 殭屍) are not converted but swapped for what each locale's Minecraft calls them (下界合金, 末影人, 喪屍), so a
recipe or a creature named in the text is the one the player sees in their own game.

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


# the game's own names as Taiwan's Minecraft writes them, and as the mainland's and Hong Kong's do: taken from each
# locale's vanilla language file, only names the text uses and only where the three differ. Matched longest first, and
# kept out of the conversion, which would make the mainland's 猪布尔 of 豬布林 and 发送门 of 傳送門
MAINLAND_NAMES = {
    "獄髓錠": "下界合金锭", "獄髓方塊": "下界合金块", "獄髓碎片": "下界合金碎片", "獄髓": "下界合金",
    "地獄傳送門": "下界传送门", "地獄磚": "下界砖块", "地獄": "下界",
    "終界之眼": "末影之眼", "終界使者": "末影人", "終界蟎": "末影螨", "終界龍": "末影龙", "終界珍珠": "末影珍珠", "終界": "末地", "莽原": "热带草原", "森林府邸": "林地府邸",
    "殭屍化豬布林": "僵尸猪灵", "豬布林蠻兵": "猪灵蛮兵", "豬布林": "猪灵", "豬屍獸": "僵尸疣猪兽", "豬布獸": "疣猪兽",
    "烈焰使者": "烈焰人", "岩漿立方怪": "岩浆怪", "沉屍": "溺尸", "劫毀獸": "劫掠兽", "蠹魚": "蠹虫", "伏守者": "监守者",
    "凋零骷髏": "凋灵骷髅", "凋零怪": "凋灵", "流髑": "流浪者", "枯骸": "焦骸",
    "黃金方塊": "金块", "鐵方塊": "铁块", "鑽石方塊": "钻石块", "金原礦方塊": "粗金块", "金原礦": "粗金", "鐵原礦": "粗铁",
    "銀原礦方塊": "粗银块", "銀原礦": "粗银", "鵝卵石": "圆石", "木棒": "木棍", "釣竿": "钓鱼竿", "螢石粉": "荧石粉",
    "傳送門": "传送门", "生怪蛋": "刷怪蛋",
}
HONG_KONG_NAMES = {
    "獄髓錠": "地獄合金錠", "獄髓方塊": "地獄合金磚", "獄髓碎片": "地獄合金碎片", "獄髓": "地獄合金",
    "殭屍化豬布林": "喪屍豬人", "殭屍村民": "喪屍村民", "殭屍": "喪屍", "豬布林蠻兵": "殘暴豬人", "豬布林": "豬人",
    "豬布獸": "野豬獸", "伏守者": "沉靈守衞", "岩漿立方怪": "巖漿史萊姆", "嘎枝": "異響樹妖",
    "流髑": "流浪者", "枯骸": "旱骨", "沼骸": "沼骨",
    "黃金方塊": "金磚", "鐵方塊": "鐵磚", "鑽石方塊": "鑽石磚", "金原礦方塊": "粗金磚", "金原礦": "粗金", "鐵原礦": "粗鐵",
    "銀原礦方塊": "粗銀磚", "銀原礦": "粗銀", "鵝卵石": "碎石", "木棒": "木棍", "釣竿": "魚竿", "火把": "火炬",
    "告示牌": "指示牌", "生怪蛋": "生成蛋",
}


def named(text, names):
    """The game's names in the text, longest first, set aside: gives the text with stand-ins, and how to put them back."""
    marks = {word: f"\ue002{i}\ue003" for i, word in enumerate(names)}
    marked = longest(text, marks)

    def back(out):
        for word, mark in marks.items():
            out = out.replace(mark, names[word])
        return out
    return marked, back


def hong_kong(text):
    text, back = named(text, HONG_KONG_NAMES)
    return back(longest(longest(text, TW_FORMS), HK_FORMS))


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
    text, back = named(text, MAINLAND_NAMES)
    held = []
    for i, word in enumerate(KEEP):
        if word in text:
            text = text.replace(word, f"{i}")
            held.append((i, TIDY.convert(word)))
    out = TIDY.convert(MAINLAND.convert(text))
    for i, word in held:
        out = out.replace(f"{i}", word)
    out = back(out)
    # a traditional form the word tables let through (擡), the animal's 牠, which the mainland writes 它, and 喔 for 哦
    return out.replace("擡", "抬").replace("牠", "它").replace("喔", "哦").translate(QUOTES)


def write(code, lines):
    rows = (f"  {json.dumps(k, ensure_ascii=False)}: {json.dumps(v, ensure_ascii=False)}" for k, v in lines.items())
    text = "{\n" + ",\n".join(rows) + "\n}\n"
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
