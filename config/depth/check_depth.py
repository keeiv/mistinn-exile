"""Looks past the layout of the code, at mistakes that compile, pass review and are found by a player.

Run by CI on every pull request. Each rule comes from a fault this project had, or was one line away from:

- memory: a static collection that remembers players, creatures or levels is weak, or something forgets it. A
  singleplayer game opens world after world in one process, so what outlives a world turns up in the next one;
- death: saved data kept on a hunter says what death does to it: .copyOnDeath(), or a word about death in its Javadoc;
- wire: a number that came in a message is checked before it picks an enum constant. The other side may be another version;
- words: every whole translation key in the code has its text, and a text takes the same arguments in every language.
  A lone '%' in a text with arguments makes the game show the raw line;
- data: what recipes, loot tables and advancements name of the mod's own exists;
- worth: an item whose id reads like plain iron or gold has a tier of its own;
- lists: every game test and every mixin is in the file that has it run, and nothing listed is missing;
- quiet: no exception is swallowed without a word on why, and the server's thread never sleeps;
- company: salt and achievements for a kill go to everyone who had a hand in it (Spoils), not to whoever struck last;
- keys: no two of the mod's keys start out on the same one, for the game presses both;
- hearing: every sound that is not music or a menu's has a subtitle, and its text, for a player who cannot hear it;
- clock: a world's age is not added to a part of a tick as it is. It is a long, the sum is a float, and after sixty hours
  of play a float that size only counts in half ticks: whatever moves by it goes jerky in old worlds and nowhere else;
- guide: no file names a folder on somebody's own computer, and no Python line is over 140 columns.

A static collection that has to outlive a world goes in config/depth/kept.json with the reason: "Class.FIELD": "why".
Two keys that share one on purpose go in config/depth/shared_keys.json: "KEY_X": "why".

usage: python config/depth/check_depth.py
"""
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "src/main/resources"
MOD = RES / "assets/mistinn"
HERE = Path(__file__).parent

COLLECTION = re.compile(r"^[ \t]*(?:(?:private|public|protected)\s+)?static\s+(?:final\s+)?(?:java\.util\.)?"
                        r"(?:\w*(?:Map|Set|List|Deque|Queue))<([^=;(){}\n]*)>\s+(\w+)\s*=\s*([^;]*);", re.M)
# what a world takes with it when it closes
LIVING = re.compile(r"\b(?:UUID|ServerPlayer|LocalPlayer|Player|LivingEntity|Entity|Mob|ServerLevel|Level|MinecraftServer)\b")
# a level's name, and a function that is only handed one, outlive it harmlessly
NAMES_ONLY = re.compile(r"ResourceKey<Level>|\w*(?:Function|Supplier|Consumer|Predicate)<[^<>]*(?:<[^<>]*>[^<>]*)*>")
LEAVES = re.compile(r"\b(?:LEAVE|DISCONNECT|SERVER_STOPPED|SERVER_STOPPING)\b")
HOLDERS = r"(?:player|hunter|casualty|owner|rescuer|newPlayer)"
MATERIAL = re.compile(r"^(?:iron|gold|golden|chainmail)_|netherite|diamond|emerald")
# a drive or a home folder, unless it is where everybody's Java is
FOLDER = re.compile(r"(?<![\w.:/])(?:[A-Za-z]:[\\/]+(?!Program Files)[\w.]|/(?:home|Users|[a-z])/[A-Za-z]\w*/)")
WRITTEN = {".java", ".py", ".ps1", ".md", ".txt", ".json", ".yml", ".xml", ".gradle", ".properties", ".toml"}
ARGUMENT = re.compile(r"%(?:(\d+)\$)?([A-Za-z%])")

# Chinese or Japanese put straight on the screen: literal("…"), append("…"), append(first ? " " : "…")
FIXED = re.compile(r"\b(?:literal|append)\((?:[^\"()]*\"[^\"]*\" : )?\"([^\"]*[\u3000-\u30ff\u4e00-\u9fff\uff00-\uffef][^\"]*)\"")


def read(path):
    return path.read_bytes().decode("utf-8").replace("\r\n", "\n")


def sources(*sides):
    return {path: read(path) for side in sides for path in sorted((ROOT / f"src/{side}/java").rglob("*.java"))}


def place(path, text, index):
    return f"{path.relative_to(ROOT).as_posix()}:{text.count(chr(10), 0, index) + 1}"


def statement(text, start):
    """The text from start to the ';' that ends its statement, brackets closed."""
    depth = 0
    for index in range(start, len(text)):
        depth += text[index] in "({"
        depth -= text[index] in ")}"
        if text[index] == ";" and depth <= 0:
            return text[start:index]
    return text[start:]


def memory(code):
    """Static collections about the living that nothing forgets."""
    kept = json.loads(read(HERE / "kept.json"))
    seen = set()
    everything = "\n".join(code.values())
    # cleared from another class: by its full name, or by a static import
    elsewhere = set(re.findall(r"\b([A-Z]\w*\.[A-Z_]+)\.clear\(\)", everything))
    for text in code.values():
        for owner, name in re.findall(r"^import static [\w.]*\.([A-Z]\w*)\.([A-Z_]+);", text, re.M):
            if f"{name}.clear()" in text:
                elsewhere.add(f"{owner}.{name}")
    for path, text in code.items():
        for found in COLLECTION.finditer(text):
            types, name, made = found.groups()
            field = f"{path.stem}.{name}"
            if "Weak" in made or not re.search(r"\bnew\b|newKeySet|synchronized", made):
                continue
            about = NAMES_ONLY.sub("", types)
            for record in re.findall(r"\b[A-Z]\w*\b", about):
                held = re.search(rf"\brecord {record}\(([^)]*)\)", text)
                about += " " + NAMES_ONLY.sub("", held.group(1)) if held else ""
            if not LIVING.search(about):
                continue
            emptied = re.search(rf"\b{name}\.(?:clear\(\)|forEach\(\w+::clear\))", text)
            let_go = LEAVES.search(text) and re.search(rf"\b{name}\.(?:remove|removeIf)\(", text)
            if emptied or let_go or field in elsewhere:
                continue
            seen.add(field)
            if field not in kept:
                yield (f"{place(path, text, found.start(2))}: {name} remembers the living and never forgets them. The next world opened in "
                       "this process inherits the lot. Make it with Fleeting.byHunter() or Fleeting.inWorld(), clear it on "
                       "SERVER_STOPPED, key it weakly, or, if it truly has to outlive a world, say why in config/depth/kept.json.")
    for field in sorted(set(kept) - seen):
        yield f"config/depth/kept.json: {field} is excused from being forgotten, and no longer needs to be. Take the line out."


def death(code):
    """Saved data on a hunter that dies with them, and does not say so."""
    on_hunters = set()
    for path, text in code.items():
        for name in re.findall(rf"\b{HOLDERS}(?:\(\))?\.\w*Attached\w*\(([\w.]+)", text):
            owner, _, field = name.rpartition(".")
            on_hunters.add(f"{owner.rpartition('.')[2] or path.stem}.{field}")
    for path, text in code.items():
        for found in re.finditer(r"\bAttachmentType<[^;=]{1,160}>\s+(\w+)\s*=", text):
            name = found.group(1)
            body = statement(text, found.end())
            if "persistent" not in body.lower() or "copyOnDeath" in body:
                continue
            if f"{path.stem}.{name}" not in on_hunters:
                continue
            before = text[:found.start()]
            doc = before[before.rfind("/**"):] if "/**" in before else ""
            if not re.search(r"\bdeath|\bdies?\b|\bdying\b|\brespawn", doc, re.I):
                yield (f"{place(path, text, found.start(1))}: {name} is saved with the hunter and gone the moment they die. That may be "
                       "the idea. Add .copyOnDeath(), or say in its Javadoc that death ends it, so that the next reader need not guess.")


def wire(code):
    """Enum constants picked by a number straight out of a message."""
    for path, text in code.items():
        for found in re.finditer(r"\.values\(\)\[(\w*[pP]ayload\.(\w+)\(\))\]", text):
            before = text[max(0, found.start() - 600):found.start()]
            if f"{found.group(1)} >= 0" in before and f"{found.group(1)} < " in before:
                continue
            if f"{found.group(1)} < 0" in before and f"{found.group(1)} >= " in before:
                continue
            yield (f"{place(path, text, found.start())}: {found.group(2)}() picks an enum constant without anyone asking whether there is "
                   "one. A message from another version, or from someone curious, crashes whoever reads it. Check it is at least 0 and "
                   "below values().length first, and drop the message when it is not.")


def arguments(text):
    """Which arguments a text takes, as the game counts them, and whether a stray '%' spoils it."""
    taken, count = set(), 0
    for number, kind in ARGUMENT.findall(text):
        if kind == "%":
            continue
        count += not number
        taken.add(int(number) if number else count)
    return taken, "%" in ARGUMENT.sub("", text)


def words(code):
    lang = {path.stem: json.loads(read(path)) for path in sorted((MOD / "lang").glob("*.json"))}
    known = lang["en_gb"]
    for path, text in code.items():
        for found in re.finditer(r"\b(?:translatable|I18n\.get)\(\s*\"([^\"\s]*\bmistinn\b[^\"\s]*)\"\s*[,)]", text):
            if found.group(1) not in known:
                yield (f"{place(path, text, found.start(1))}: {found.group(1)} is in no language file. Players would be shown the key, "
                       "which is not a language anybody speaks. Add it to en_gb, zh_tw and ja_jp, and derive the rest.")
        # words for before any language is known are written in both, with " / " between them
        for found in FIXED.finditer(text):
            if " / " not in found.group(1):
                yield (f"{place(path, text, found.start(1))}: \"{found.group(1)}\" is written into the code. An English player gets it "
                       "too, and wonders. Give it a key and let each language write its own.")
    for key, line in known.items():
        wanted, _ = arguments(line)
        for code_name, lines in lang.items():
            if key not in lines:
                continue
            taken, stray = arguments(lines[key])
            if taken != wanted:
                yield (f"lang/{code_name}.json: {key} takes arguments {sorted(taken)}, en_gb takes {sorted(wanted)}. "
                       "Somebody's number is going to go missing in one of them. Give both the same placeholders.")
            if stray and taken:
                yield (f"lang/{code_name}.json: {key} has a bare '%' beside its arguments. The game gives up on such a line and shows it "
                       "raw. Write it as '%%'.")


def data():
    items = {path.stem for path in (MOD / "items").glob("*.json")} | {path.stem for path in (MOD / "blockstates").glob("*.json")}
    for kind in ("recipe", "loot_table", "advancement"):
        for path in sorted((RES / "data").glob(f"*/{kind}/**/*.json")):
            for name in sorted(set(re.findall(r"\"(?:id|item|items|name|result)\":\s*\"mistinn:([a-z0-9_]+)\"", read(path)))):
                if name not in items:
                    yield (f"{path.relative_to(ROOT).as_posix()}: names mistinn:{name}, and there is no such thing. The game drops the "
                           "whole file and mentions it once, in a log. Correct the id, or register the item.")


def worth(code):
    """Items the tier table leaves to be judged by their id, which would take them for plain iron or gold."""
    tiers = next(text for path, text in code.items() if path.stem == "Tiers")
    for path, text in code.items():
        for found in re.finditer(r"\bItem (\w+) = register\(\"([a-z0-9_]+)\"", text):
            if MATERIAL.search(found.group(2)) and not re.search(rf"\b{found.group(1)}\b", tiers):
                yield (f"{place(path, text, found.start(1))}: {found.group(2)} has no tier of its own, and its id alone makes it a piece "
                       "of plain metal, coloured to match. Give it one in Tiers.")


def lists(code, tests):
    entry = json.loads(read(ROOT / "src/gametest/resources/fabric.mod.json"))["entrypoints"]
    listed = {name.rsplit(".", 1)[-1] for names in entry.values() for name in names}
    written = {path.stem for path, text in tests.items() if re.search(r"\bimplements\b[^{]*\bFabricClientGameTest\b|@GameTest\b", text)}
    for name in sorted(written - listed):
        yield (f"{name}: a test in no entrypoint of src/gametest/resources/fabric.mod.json. It has never failed, because it has never run. "
               "List it there.")
    for name in sorted(listed - {path.stem for path in tests}):
        yield (f"src/gametest/resources/fabric.mod.json: lists {name}, which does not exist. The test run ends before it begins. Take it "
               "out.")
    java = {path.relative_to(path.parents[len(path.relative_to(ROOT).parts) - 4]).with_suffix("").as_posix() for path in [*code, *tests]}
    for path in sorted((ROOT / "src").glob("*/resources/*mixins.json")):
        config = json.loads(read(path))
        package = config["package"].replace(".", "/") + "/"
        there = {name[len(package):].replace("/", ".") for name in java if name.startswith(package) and "/" not in name[len(package):]}
        named = {name for side in ("mixins", "client", "server") for name in config.get(side, [])}
        for name in sorted(there - named):
            yield (f"{path.relative_to(ROOT).as_posix()}: does not list {name}. A mixin nobody applies is a very long comment. List it, "
                   "or delete it.")
        for name in sorted(n for n in named - there if "." not in n):
            yield (f"{path.relative_to(ROOT).as_posix()}: lists {name}, which does not exist. The game stops at its own front door. Take "
                   "it out.")


def quiet(code):
    for path, text in code.items():
        for found in re.finditer(r"\bcatch \([^)]*\) \{\s*\}", text):
            yield (f"{place(path, text, found.start())}: an exception caught and never mentioned again. Log it, handle it, or leave a line "
                   "saying why it does not matter.")
        for found in re.finditer(r"\bThread\.sleep\(|\bSystem\.exit\(", text):
            if "/src/main/" in path.as_posix():
                yield (f"{place(path, text, found.start())}: {found.group(0)}...) in the mod's own code. Everyone in the world stops with "
                       "it. Count ticks instead.")


def company(code):
    """Rewards for a kill that only the last blow gets."""
    for path, text in code.items():
        for found in re.finditer(r"\b(?:SaltService\.(?:add|reward|share)|AchievementService\.grant)\((killer|player)\b", text):
            # a hunter called player is one like any other, unless the damage has just named them
            before = text[max(0, found.start() - 400):found.start()]
            if found.group(1) == "player" and "source.getEntity() instanceof ServerPlayer player" not in before:
                continue
            above = text[:found.start()].split("\n")[-2].strip()
            if above.startswith("//") and "alone" in above:
                continue
            yield (f"{place(path, text, found.start())}: this goes to whoever struck last, and to nobody they fought beside. One hunter "
                   "does the work, another gets the salt, and a friendship ends. Pay with Spoils.split, or grant it to each of "
                   "Spoils.sharers. If it really is one hunter's alone, say so in a // line above it, with the word alone.")


def keys(code):
    """Two of the mod's keys that start out on the same one."""
    shared = json.loads(read(HERE / "shared_keys.json"))
    taken = {}
    for path, text in code.items():
        for found in re.finditer(r"\bnew KeyMapping\(\s*\"([\w.]+)\",\s*InputConstants\.(\w+)", text):
            taken.setdefault(found.group(2), []).append((found.group(1), place(path, text, found.start())))
    for key, uses in sorted(taken.items()):
        if len(uses) > 1 and key not in shared:
            yield (f"{uses[-1][1]}: {uses[-1][0]} starts out on {key}, where {uses[0][0]} already lives ({uses[0][1]}). The game presses "
                   "both. Choose another key, or make sure only one of them ever answers and say how in config/depth/shared_keys.json.")
    for key in sorted(shared):
        if len(taken.get(key, [])) < 2:
            yield f"config/depth/shared_keys.json: {key} is excused for being shared, and is not shared. Take the line out."


def hearing():
    """Sounds a player who cannot hear them would never know of."""
    known = json.loads(read(MOD / "lang/en_gb.json"))
    for name, sound in json.loads(read(MOD / "sounds.json")).items():
        if name.startswith(("music.", "ui.")):
            continue
        subtitle = sound.get("subtitle")
        if subtitle is None:
            yield (f"sounds.json: {name} has no subtitle. A player who cannot hear it is attacked by nothing in particular. Give it one, "
                   "with its text in every language.")
        elif "mistinn" in subtitle and subtitle not in known:
            yield (f"sounds.json: {name} is captioned {subtitle}, which is in no language file. The caption reads exactly like that. Add "
                   "its text.")


def titles():
    """Things the game itself shows by their file's name, where nobody wrote them a better one."""
    known = json.loads(read(MOD / "lang/en_gb.json"))
    named = {sound["name"] if isinstance(sound, dict) else sound for name, event in json.loads(read(MOD / "sounds.json")).items()
             if not name.startswith("ui.") for sound in event["sounds"]}
    for name in sorted(n for n in named if n.startswith("mistinn:music/")):
        key = name.replace(":", ".").replace("/", ".").removesuffix("_intro")
        if key not in known:
            yield (f"sounds.json: {name} has no title. The pause screen will announce that {key} is playing. Name it in every language.")
    tags = ROOT / "src/main/resources/data/mistinn/tags/item"
    for path in sorted(tags.rglob("*.json")):
        key = "tag.item.mistinn." + path.relative_to(tags).with_suffix("").as_posix().replace("/", ".")
        if key not in known:
            yield f"{path.relative_to(ROOT).as_posix()}: a tag without a name. Recipe viewers show it as {key}. Name it in every language."


def clock(code):
    """A long game time and a partial tick added up in a float, before anything is taken from the time."""
    part = r"\s*\+\s*(?:\w+(?:\(\))?\.)*\w*[pP]artial\w*"
    for path, text in code.items():
        long = "|".join(re.escape(name) for name in sorted(set(re.findall(r"\blong (\w+)\b(?!\()", text))))
        named = rf"|(?<![-%.\w] )(?<![.\w])(?:{long})" if long else ""
        for found in re.finditer(rf"(?:\bgetGameTime\(\){named}){part}", text):
            yield (f"{place(path, text, found.start())}: '{found.group(0)}' makes a float of the world's age. Smooth in a new "
                   "world, in jerks in one played for sixty hours. Take the start off first, or put (double) before the part of a tick.")


def guide():
    """What the contributing guide and the code style ask of every file, and no other check looks at."""
    listed = subprocess.run(["git", "ls-files"], cwd=ROOT, capture_output=True, encoding="utf-8", check=True).stdout.splitlines()
    for name in listed:
        path = ROOT / name
        if path.suffix not in WRITTEN or not path.is_file():
            continue
        for number, line in enumerate(read(path).splitlines(), 1):
            if FOLDER.search(line):
                yield (f"{name}:{number}: a folder on somebody's own computer. Nobody else has it, and now everybody knows about it. "
                       "Write the path from the repository's root, or leave it out.")
            if path.suffix == ".py" and len(line) > 140:
                yield f"{name}:{number}: {len(line)} columns. Python here stops at 140, this check included. Break the line."


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    main_code, client, tests = sources("main"), sources("client"), sources("gametest")
    code = {**main_code, **client}
    problems = [*memory(code), *death(code), *wire(code), *words(code), *data(), *worth(code), *lists(code, tests), *quiet(code),
                *clock(code), *company(code), *keys(code), *hearing(), *titles(), *guide()]
    for problem in problems:
        print(problem)
    if problems:
        print(f"\n{len(problems)} problem{'' if len(problems) == 1 else 's'} below the surface, each with its place above. "
              "All of it compiles. That was never the question.")
        sys.exit(1)
    print("depth: ok")


if __name__ == "__main__":
    main()
