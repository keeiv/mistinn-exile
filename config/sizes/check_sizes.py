"""Keeps the project's Java files a size a person can hold in their head.

Run by CI on every pull request and by the pre-commit hook.

- A Java file under src/ may run to LIMIT lines.
- The files that were already longer when this check came in are listed in config/sizes/oversized.json with the
  length they had. Each may shrink, never grow. Split one below LIMIT and it leaves the list.
- Nothing new joins the list: a new file over LIMIT, or a listed one grown past its mark, is split instead.

    python config/sizes/check_sizes.py            check
    python config/sizes/check_sizes.py --update   lower the marks to what the files are now, and drop the files
                                                   now within LIMIT or gone (it never raises a mark or adds a file)
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LIST = ROOT / "config" / "sizes" / "oversized.json"
LIMIT = 600


def lengths():
    """Every Java file under src/, by its path from the repository root, with its line count."""
    out = {}
    for path in sorted((ROOT / "src").rglob("*.java")):
        with path.open(encoding="utf-8") as fh:
            out[path.relative_to(ROOT).as_posix()] = sum(1 for _ in fh)
    return out


def load():
    return json.loads(LIST.read_text(encoding="utf-8")) if LIST.exists() else {}


def problems(files, listed):
    found = []
    for path, lines in files.items():
        mark = listed.get(path)
        if mark is None and lines > LIMIT:
            found.append(f"{path}: {lines} lines. The limit is {LIMIT}, and this file is new to being long. "
                         f"It is not too late to split it into classes that each do one thing.")
        elif mark is not None and lines > mark:
            found.append(f"{path}: {lines} lines, grown past its mark of {mark} in config/sizes/oversized.json. "
                         f"Listed files are allowed to shrink. Move what was added (or something older) into a class of its own.")
    for path, mark in listed.items():
        if path not in files:
            found.append(f"{path}: listed in config/sizes/oversized.json but gone. Run python config/sizes/check_sizes.py --update.")
        elif files[path] <= LIMIT:
            found.append(f"{path}: {files[path]} lines, within the limit now, yet still listed at {mark}. "
                         f"Run python config/sizes/check_sizes.py --update and enjoy it.")
        elif files[path] < mark:
            found.append(f"{path}: {files[path]} lines, shorter than its mark of {mark}. "
                         f"Run python config/sizes/check_sizes.py --update so the mark follows it down.")
    return found


def main():
    files = lengths()
    listed = load()
    if "--update" in sys.argv[1:]:
        lowered = {path: min(mark, files[path]) for path, mark in listed.items() if path in files and files[path] > LIMIT}
        LIST.write_text(json.dumps(dict(sorted(lowered.items())), indent=2) + "\n", encoding="utf-8", newline="\n")
        print(f"wrote {LIST.relative_to(ROOT).as_posix()}: {len(lowered)} files still over {LIMIT} lines")
        listed = lowered
    found = problems(files, listed)
    for problem in found:
        print(problem)
    if found:
        print(f"\n{len(found)} problem{'' if len(found) == 1 else 's'}, each with its file above.")
        sys.exit(1)
    print(f"sizes: ok ({len(listed)} files still over {LIMIT} lines, none growing)")


if __name__ == "__main__":
    main()
