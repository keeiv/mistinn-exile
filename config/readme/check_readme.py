"""Keeps the two READMEs telling the same story.

Run by CI on every pull request. README.md is the primary version and docs/README.en.md its translation; the English one
once went months describing a boss with three moves that had thirty-seven.

- Both have the same headings, level by level, but for those in ONLY_CHINESE.
- Both show the same pictures.
- Every table has as many rows in one as in the other, so a feature added to one is not missed in the other.
- Every link to a heading leads to one.

    python config/readme/check_readme.py
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CHINESE = ROOT / "README.md"
ENGLISH = ROOT / "docs" / "README.en.md"
# told in Chinese alone: the English CONTRIBUTING says where things are
ONLY_CHINESE = {"專案結構"}


def prose(path):
    """The page without its code blocks, whose lines are nobody's headings."""
    return re.sub(r"^```.*?^```", "", path.read_text(encoding="utf-8"), flags=re.M | re.S)


def sections(text):
    """Each heading as (level, title, rows in its tables)."""
    out = []
    for line in text.splitlines():
        head = re.match(r"(#{2,4}) (.+)", line)
        if head:
            out.append([len(head[1]), head[2].strip(), 0])
        elif line.startswith("|") and out:
            out[-1][2] += 1
    return [section for section in out if section[1] not in ONLY_CHINESE]


def pictures(text):
    return set(re.findall(r"images/[\w.-]+", text))


def anchor(title):
    """The name GitHub gives a heading's link."""
    return re.sub(r"[^\w\- ]", "", title.lower()).replace(" ", "-")


def problems():
    found = []
    pages = {path: prose(path) for path in (CHINESE, ENGLISH)}
    chinese, english = sections(pages[CHINESE]), sections(pages[ENGLISH])
    for ours, theirs in zip(chinese, english):
        if ours[0] != theirs[0]:
            found.append(f"the headings part ways at '{ours[1]}' (README.md) and '{theirs[1]}' (docs/README.en.md). "
                         "One of them has a section the other never heard of.")
            break
        if ours[2] != theirs[2]:
            found.append(f"'{ours[1]}' has {ours[2]} table lines and '{theirs[1]}' has {theirs[2]}. Somebody translated most of it.")
    else:
        if len(chinese) != len(english):
            longer, name = (chinese, "README.md") if len(chinese) > len(english) else (english, "docs/README.en.md")
            found.append(f"{name} goes on after the other has finished, from '{longer[min(len(chinese), len(english))][1]}'.")
    for name in sorted(pictures(pages[CHINESE]) ^ pictures(pages[ENGLISH])):
        found.append(f"{name} is in only one of the READMEs. A picture needs no translating, only its description does.")
    for path, text in pages.items():
        there = {anchor(title) for title in re.findall(r"^#{1,4} (.+)$", text, flags=re.M)}
        for link in sorted(set(re.findall(r"\]\(#([^)]+)\)", text)) - there):
            found.append(f"{path.relative_to(ROOT).as_posix()}: a link to #{link}, where there is nothing.")
    return found


def main():
    found = problems()
    for line in found:
        print(f"readme: {line}")
    if found:
        print(f"readme: {len(found)} things to mend, in README.md or docs/README.en.md.")
        return 1
    print("readme: ok (both tell the same story)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
