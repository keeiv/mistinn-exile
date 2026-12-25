"""American English from British: en_us.json is en_gb.json in American spelling, and nothing else.

The mod's English is written in en_gb.json. en_us.json is never edited by hand: run this after changing en_gb.json, and
commit both. The game falls back to en_us for any key a language lacks, so it has to hold every line.

usage: python config/lang/derive_en_us.py [--check]
   --check  only says whether en_us.json is what en_gb.json makes (CI runs it this way, through check_names.py)
"""
import json
import re
import sys
from pathlib import Path

LANG = Path(__file__).resolve().parents[2] / "src/main/resources/assets/mistinn/lang"

# British spellings the text uses, and their American forms; a word not here is spelt the same in both
SPELLINGS = [
    (r"\b([Pp])ractis(e|ed|es|ing)\b", r"\1ractic\2"),
    (r"\b([Aa])rmour", r"\1rmor"),
    (r"\b([Cc])olour", r"\1olor"),
    (r"\bgrey", "gray"),
    (r"\bGrey", "Gray"),
    (r"\b([Cc])entre", r"\1enter"),
    (r"\b([Tt])yre", r"\1ire"),
    (r"\b([Dd])efence", r"\1efense"),
    (r"\b([Oo])ffence", r"\1ffense"),
    (r"\b([Hh])onour", r"\1onor"),
    (r"\b([Ff])avour", r"\1avor"),
    (r"\b([Bb])ehaviour", r"\1ehavior"),
    (r"\b([Nn])eighbour", r"\1eighbor"),
    (r"\b([Hh])arbour", r"\1arbor"),
    (r"\b([Ll])abour", r"\1abor"),
    (r"\b([Rr])umour", r"\1umor"),
    (r"\b([Vv])apour", r"\1apor"),
    (r"\b([Mm])etre", r"\1eter"),
    (r"\b([Ll])itre", r"\1iter"),
    (r"\b([Tt])heatre", r"\1heater"),
    (r"\b([Tt])ravell(ed|ing|er|ers)\b", r"\1ravel\2"),
    (r"\b([Cc])ancell(ed|ing)\b", r"\1ancel\2"),
    (r"\b([Ll])abell(ed|ing)\b", r"\1abel\2"),
    (r"\b([Ss])ignall(ed|ing)\b", r"\1ignal\2"),
    (r"\b([Pp])encill(ed|ing)\b", r"\1encil\2"),
    (r"\b([Rr])ealis(e|ed|es|ing)\b", r"\1ealiz\2"),
    (r"\b([Rr])ecognis(e|ed|es|ing)\b", r"\1ecogniz\2"),
    (r"\b([Oo])rganis(e|ed|es|ing)\b", r"\1rganiz\2"),
    (r"\b([Aa])nalys(e|ed|es|ing)\b", r"\1nalyz\2"),
    (r"\b([Ss])tabilis(e|ed|er|es|ing)\b", r"\1tabiliz\2"),
    (r"\b([Tt])owards\b", r"\1oward"),
    (r"\bwhilst\b", "while"),
    (r"\bWhilst\b", "While"),
    (r"\bamongst\b", "among"),
    (r"\bAmongst\b", "Among"),
]


def american(text):
    for a, b in SPELLINGS:
        text = re.sub(a, b, text)
    return text


def derived():
    gb = json.loads((LANG / "en_gb.json").read_text(encoding="utf-8"))
    return {key: american(value) for key, value in gb.items()}


def write(lines):
    rows = (f"  {json.dumps(k, ensure_ascii=False)}: {json.dumps(v, ensure_ascii=False)}" for k, v in lines.items())
    text = "{\n" + ",\n".join(rows) + "\n}\n"
    (LANG / "en_us.json").write_text(text, encoding="utf-8", newline="\n")


def differences():
    """Where en_us.json is not what en_gb.json makes."""
    us = json.loads((LANG / "en_us.json").read_text(encoding="utf-8"))
    want = derived()
    problems = []
    for key in want:
        if key not in us:
            problems.append(f"{key}: in en_gb.json, missing from en_us.json. Run python config/lang/derive_en_us.py.")
        elif us[key] != want[key]:
            problems.append(f"{key}: en_us.json says \"{us[key]}\", en_gb.json makes \"{want[key]}\". en_us is written from en_gb, "
                            "not by hand: change en_gb.json and run python config/lang/derive_en_us.py.")
    for key in us:
        if key not in want:
            problems.append(f"{key}: in en_us.json only. Write it in en_gb.json and run python config/lang/derive_en_us.py.")
    return problems


if __name__ == "__main__":
    if "--check" in sys.argv:
        found = differences()
        print("\n".join(found) if found else "en_us: as en_gb makes it")
        sys.exit(1 if found else 0)
    write(derived())
    print("en_us.json written from en_gb.json")
