"""Keeps the project's names fixed and its files consistent.

Two kinds of check, run by CI on every pull request:

1. Consistency (always true of the repository as it is):
   - resource paths are lower case: letters, digits, '_', '-', '.', '/' only;
   - zh_tw and en_us hold the same keys;
   - every item has its item model, and every texture a model names exists;
   - every item and block has a name in both languages;
   - every sound file sounds.json names exists, every sound file is named in a sounds.json and credited in CREDITS.md;
   - every sound event registered in MistinnSounds is in sounds.json;
   - every entity registered in code has a name in both languages.

2. The lock (config/names/locked.json): the ids a world or a player depends on and the names a player knows. Item,
   block, entity, sound event, attachment and data ids, the mod's class names, and the display names of items,
   blocks, creatures, places, chapters, modes, skills and achievements in both languages. A locked id may not
   disappear and a locked name may not change; anything new must be added to the lock.

   To add something new, or when a change to a locked name is truly meant, run
       python config/names/check_names.py --update
   and commit locked.json with the change: the diff shows exactly what was renamed or removed.

usage: python config/names/check_names.py [--update]
"""
import fnmatch
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets"
MOD = ASSETS / "mistinn"
JAVA = [ROOT / "src/main/java", ROOT / "src/client/java"]
LOCK = Path(__file__).with_name("locked.json")
LANGS = ("zh_tw", "en_us")

# display names a player knows: keys whose text is locked in both languages
NAME_KEYS = [
    r"(item|block|entity|biome|effect|enchantment)\.mistinn\.[a-z0-9_]+",
    r"achievement\.mistinn\.[a-z0-9_]+",
    r"(story|path)\.mistinn\.chapter\.[a-z0-9_]+",
    r"path\.mistinn\.title\.[a-z0-9_]+",
    r"epic\.mistinn\.part\.[a-z0-9_]+",
    r"worldmap\.mistinn\.place\.[a-z0-9_]+",
    r"mode\.mistinn\.(?!(?:title|hint)$)[a-z0-9_]+",
    r"skill\.mistinn\.[a-z0-9_]+\.name",
    r"hardship\.mistinn\.(?!(?:title|hint|only|default)$)[a-z0-9_]+",
]
NAME_RE = re.compile("|".join(f"(?:{p})" for p in NAME_KEYS))


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def langs():
    return {lang: read_json(MOD / f"lang/{lang}.json") for lang in LANGS}


def java_sources():
    for base in JAVA:
        yield from sorted(base.rglob("*.java"))


def sound_refs():
    """Every mod sound file a sounds.json names, as 'path/name.ogg'."""
    refs = set()
    for path in (ASSETS / "minecraft/sounds.json", MOD / "sounds.json"):
        if not path.exists():
            continue
        for event in read_json(path).values():
            for sound in event.get("sounds", []):
                if isinstance(sound, dict) and sound.get("type") == "event":
                    continue
                name = sound if isinstance(sound, str) else sound["name"]
                if name.startswith("mistinn:"):
                    refs.add(name[len("mistinn:"):] + ".ogg")
    return refs


def credited(files):
    """The sound files CREDITS.md does not account for: by name or pattern, or by directory in the vanilla table."""
    text = (ROOT / "CREDITS.md").read_text(encoding="utf-8")
    head, _, vanilla = text.partition("## Vanilla creature voices")
    patterns = re.findall(r"`([^`\s]+\.ogg)`", head)
    dirs = []
    for row in re.findall(r"^\| ([^|]+)\|", vanilla, re.M):
        dirs += ["entity/vanilla/" + d for d in re.findall(r"`([a-z0-9_/]+/)`", row)]
    return [f for f in files if not any(fnmatch.fnmatch(f, p) for p in patterns) and not any(f.startswith(d) for d in dirs)]


def registered(file, pattern):
    text = (ROOT / "src/main/java/life/shizune/mistinn/registry" / file).read_text(encoding="utf-8")
    return sorted(set(re.findall(pattern, text)))


def current():
    """What the repository holds now, in the lock's shape."""
    lang = langs()
    data = sorted(str(p.relative_to(RES / "data")).replace("\\", "/") for p in (RES / "data").rglob("*.json"))
    attachments = set()
    classes = set()
    for source in java_sources():
        text = source.read_text(encoding="utf-8")
        attachments.update(re.findall(r"buildAndRegister\(\s*Mistinn\.id\(\s*\"([a-z0-9_./]+)\"", text))
        for base in JAVA:
            if base in source.parents:
                classes.add(str(source.relative_to(base).with_suffix("")).replace("\\", "/").replace("/", "."))
    names = {}
    for code in LANGS:
        names[code] = {k: v for k, v in sorted(lang[code].items()) if NAME_RE.fullmatch(k)}
    return {
        "items": sorted(p.stem for p in (MOD / "items").glob("*.json")),
        "blocks": sorted(p.stem for p in (MOD / "blockstates").glob("*.json")),
        "entities": registered("MistinnEntities.java", r"register\(\s*\"([a-z0-9_]+)\""),
        "sound_events": sorted(read_json(MOD / "sounds.json")),
        "attachments": sorted(attachments),
        "data": data,
        "classes": sorted(classes),
        "names": names,
    }


def consistency():
    problems = []
    for path in RES.rglob("*"):
        rel = str(path.relative_to(RES)).replace("\\", "/")
        if path.is_file() and not re.fullmatch(r"[a-z0-9_./-]+", rel) and not rel.endswith("fabric.mod.json"):
            problems.append(f"resource path not lower case: {rel}")
    lang = langs()
    for a, b in ((LANGS[0], LANGS[1]), (LANGS[1], LANGS[0])):
        for key in sorted(set(lang[a]) - set(lang[b])):
            problems.append(f"{key} is in {a} but not in {b}")
    items = sorted(p.stem for p in (MOD / "items").glob("*.json"))
    for item in items:
        definition = read_json(MOD / f"items/{item}.json")
        for model in re.findall(r"\"model\":\s*\"mistinn:([a-z0-9_/]+)\"", json.dumps(definition)):
            if not (MOD / f"models/{model}.json").exists():
                problems.append(f"item {item} names a missing model {model}")
        for code in LANGS:
            if f"item.mistinn.{item}" not in lang[code] and f"block.mistinn.{item}" not in lang[code]:
                problems.append(f"item {item} has no {code} name")
    for model in (MOD / "models").rglob("*.json"):
        for texture in re.findall(r"\"mistinn:([a-z0-9_/]+)\"", json.dumps(read_json(model).get("textures", {}))):
            if not (MOD / f"textures/{texture}.png").exists():
                problems.append(f"model {model.relative_to(MOD)} names a missing texture {texture}")
    for block in sorted(p.stem for p in (MOD / "blockstates").glob("*.json")):
        # a wall sign is named after its sign, as the game does
        shown = block.replace("_wall_", "_") if "_wall_" in block and block.endswith("sign") else block
        for code in LANGS:
            if f"block.mistinn.{shown}" not in lang[code]:
                problems.append(f"block {block} has no {code} name")
    refs = sound_refs()
    files = sorted(str(p.relative_to(MOD / "sounds")).replace("\\", "/") for p in (MOD / "sounds").rglob("*.ogg"))
    for ref in sorted(refs - set(files)):
        problems.append(f"sounds.json names a missing file sounds/{ref}")
    for file in sorted(set(files) - refs):
        problems.append(f"sounds/{file} is not named in any sounds.json")
    for file in credited(files):
        problems.append(f"sounds/{file} is not credited in CREDITS.md")
    in_code = set(registered("MistinnSounds.java", r"register(?:Holder)?\(\s*\"([a-z0-9_.]+)\""))
    # (sounds.json also holds events registered elsewhere: the vanilla creatures' windups, the executions)
    in_json = set(read_json(MOD / "sounds.json"))
    for event in sorted(in_code - in_json):
        problems.append(f"sound event {event} is registered but not in sounds.json")
    for entity in registered("MistinnEntities.java", r"register\(\s*\"([a-z0-9_]+)\""):
        for code in LANGS:
            if f"entity.mistinn.{entity}" not in lang[code]:
                problems.append(f"entity {entity} has no {code} name")
    return problems


def locked(now):
    if not LOCK.exists():
        return ["config/names/locked.json is missing: run with --update"]
    lock = read_json(LOCK)
    problems = []
    for kind, values in lock.items():
        if kind == "names":
            for code, keys in values.items():
                have = now["names"].get(code, {})
                for key, text in keys.items():
                    if key not in have:
                        problems.append(f"locked name {key} ({code}) was removed")
                    elif have[key] != text:
                        problems.append(f"locked name {key} ({code}) changed: {text!r} -> {have[key]!r}")
                for key in sorted(set(have) - set(keys)):
                    problems.append(f"new name {key} ({code}) is not in the lock")
            continue
        gone = sorted(set(values) - set(now.get(kind, [])))
        new = sorted(set(now.get(kind, [])) - set(values))
        problems += [f"locked {kind[:-1] if kind.endswith('s') else kind} {v} was removed or renamed" for v in gone]
        problems += [f"new {kind[:-1] if kind.endswith('s') else kind} {v} is not in the lock" for v in new]
    return problems


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    now = current()
    if "--update" in sys.argv:
        LOCK.write_text(json.dumps(now, ensure_ascii=False, indent=1) + "\n", encoding="utf-8", newline="\n")
        print(f"wrote {LOCK.relative_to(ROOT)}")
    problems = consistency() + locked(now)
    for problem in problems:
        print(problem)
    if problems:
        print(f"\n{len(problems)} problem(s). New ids and names, or a rename that is meant: "
              "python config/names/check_names.py --update, and commit locked.json.")
        sys.exit(1)
    print("names: ok")


if __name__ == "__main__":
    main()
