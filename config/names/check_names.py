"""Keeps the project's names fixed and its files consistent.

Two kinds of check, run by CI on every pull request:

1. Consistency (always true of the repository as it is):
   - text files keep .editorconfig: a newline at the end, no trailing spaces, JSON indented with spaces;
   - resource paths are lower case: letters, digits, '_', '-', '.', '/' only;
   - every language holds the same keys (en_gb, en_us and zh_tw always; any other there is held to them too), and
     en_us is en_gb in American spelling (config/lang/derive_en_us.py writes it), and zh_cn and zh_hk are what
     zh_tw makes through config/lang/derive_chinese.py;
   - every item has its item model, and every texture a model names exists;
   - every item and block has a name in every language;
   - every sound file sounds.json names exists, every sound file is named in a sounds.json and credited in CREDITS.md;
   - every sound event registered in MistinnSounds is in sounds.json;
   - every entity registered in code has a name in every language;
   - every class that declares a synced attachment (.syncWith) has its register() or init() called, so the class is loaded
     with the mod: Fabric offers a connection only the synced attachments that existed when the player joined.

2. The lock (config/names/locked.json): the ids a world or a player depends on and the names a player knows. Item,
   block, entity, sound event, attachment and data ids, the mod's class names, and the display names of items,
   blocks, creatures, places, chapters, modes, skills and achievements in every language. A locked id may not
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
# the languages that must be there; every other language file in the folder is held to the same keys
REQUIRED = ("en_gb", "en_us", "zh_tw", "ja_jp")
LANGS = tuple(sorted({p.stem for p in (MOD / "lang").glob("*.json")} | set(REQUIRED)))
sys.path.insert(0, str(ROOT / "config/lang"))
import derive_en_us  # noqa: E402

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
    return {lang: read_json(MOD / f"lang/{lang}.json") for lang in LANGS if (MOD / f"lang/{lang}.json").exists()}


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
    messages = set()
    entries = set()
    classes = set()
    for source in java_sources():
        text = source.read_text(encoding="utf-8")
        # what saves are written under, and what the two editions call the messages they send each other
        attachments.update(re.findall(r"(?:buildAndRegister\(|\bAttachmentRegistry\.(?:<[^;(]*>)?create\w*\()\s*"
                                      r"(?:[\w.]+\.)?Mistinn\.id\(\s*\"([a-z0-9_./]+)\"", text))
        messages.update(re.findall(r"\bType<(?:[\w.]*)>\(\s*(?:[\w.]+\.)?Mistinn\.id\(\s*\"([a-z0-9_./]+)\"", text))
        # everything else handed to a registry by its id: components, menus, block entities
        entries.update(f"{kind.lower()}/{name}" for kind, name in re.findall(
            r"\bRegistry\.register\(\s*BuiltInRegistries\.(\w+),\s*(?:[\w.]+\.)?Mistinn\.id\(\s*\"([a-z0-9_./]+)\"", text))
        for base in JAVA:
            if base in source.parents:
                classes.add(str(source.relative_to(base).with_suffix("")).replace("\\", "/").replace("/", "."))
    names = {}
    for code in sorted(lang):
        names[code] = {k: v for k, v in sorted(lang[code].items()) if NAME_RE.fullmatch(k)}
    return {
        "items": sorted(p.stem for p in (MOD / "items").glob("*.json")),
        "blocks": sorted(p.stem for p in (MOD / "blockstates").glob("*.json")),
        "entities": registered("MistinnEntities.java", r"register\(\s*\"([a-z0-9_]+)\""),
        "sound_events": sorted(read_json(MOD / "sounds.json")),
        "attachments": sorted(attachments),
        "messages": sorted(messages),
        "registry_entries": sorted(entries),
        "data": data,
        "classes": sorted(classes),
        "names": names,
    }


CONTROL = re.compile(r"[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]")
TEXT = re.compile(r"\.(java|json|mcmeta|gradle|xml|ya?ml|py|ps1|properties|toml|md|txt|cfg|snbt)$"
                  r"|(^|/)(gradlew|\.gitignore|\.gitattributes|\.editorconfig)$")


def tracked():
    """The repository's files as git sees them (or every file under it, outside git)."""
    import subprocess
    try:
        out = subprocess.run(["git", "ls-files"], cwd=ROOT, capture_output=True, text=True, check=True).stdout
        return [line for line in out.splitlines() if line]
    except (OSError, subprocess.CalledProcessError):
        return [p.relative_to(ROOT).as_posix() for p in ROOT.rglob("*") if p.is_file() and ".git" not in p.parts]


def layout():
    """What .editorconfig asks of every text file, so CI and the editor agree: a newline at the end, no trailing
    spaces (Markdown aside), and JSON indented with spaces (the mod's and the mixins' descriptors, and the baked
    animation clips, aside). Java's layout is Checkstyle's to judge."""
    problems = []
    for name in tracked():
        if not TEXT.search(name) or name.endswith(".java") or "/assets/mistinn/anim/" in name:
            continue
        path = ROOT / name
        if not path.exists():
            continue
        text = path.read_bytes().decode("utf-8", "replace").replace("\r\n", "\n")
        if text and not text.endswith("\n"):
            problems.append(f"{name}: no newline at the end of the file. Every other file here manages it.")
        lines = text.split("\n")
        for number, line in enumerate(lines, 1):
            bad = CONTROL.search(line)
            if bad:
                problems.append(f"{name}:{number}: an invisible control character ({bad.group(0)!r}) in the text. It "
                                "usually means a backslash was eaten on the way in; it shows as a box or a question mark.")
                break
        if not name.endswith(".md"):
            for number, line in enumerate(lines, 1):
                if line != line.rstrip(" \t"):
                    problems.append(f"{name}:{number}: trailing whitespace. Nobody can see it, and it is still here.")
                    break
        if re.search(r"\.(json|mcmeta)$", name) and not re.search(r"(^|/)(fabric\.mod|[\w.-]*mixins)\.json$", name):
            for number, line in enumerate(lines, 1):
                if line.startswith("\t"):
                    problems.append(f"{name}:{number}: indented with a tab. JSON here is indented with two spaces; "
                                    "the editor would have done it, had it been asked (.editorconfig).")
                    break
    return problems


def unsynced():
    """The classes declaring a synced attachment whose register() or init() nobody calls: loaded late, they are never synced."""
    calls = "\n".join(path.read_text(encoding="utf-8") for path in java_sources())
    for path in sorted((ROOT / "src/main/java").rglob("*.java")):
        if ".syncWith(" in path.read_text(encoding="utf-8") and not re.search(rf"\b{path.stem}\.(register|init)\(\)", calls):
            yield path.relative_to(ROOT).as_posix(), path.stem


def consistency():
    problems = layout()
    for rel, name in unsynced():
        problems.append(f"{rel}: declares a synced attachment, and nothing calls {name}.register() or init(). The class loads on first "
                        f"use, so a hunter who joined before that never hears of it. Add register() and call it from Mistinn.onInitialize.")
    for path in RES.rglob("*"):
        rel = str(path.relative_to(RES)).replace("\\", "/")
        if path.is_file() and not re.fullmatch(r"[a-z0-9_./-]+", rel) and not rel.endswith("fabric.mod.json"):
            problems.append(f"{rel}: capital letters or spaces in a resource path. The game reads lower case only, and will not say so "
                            "nicely.")
    lang = langs()
    for code in REQUIRED:
        if code not in lang:
            problems.append(f"lang/{code}.json: missing. It is one of the languages the mod is written in, not an optional extra.")
    every = set().union(*(set(lines) for lines in lang.values()))
    for code, lines in sorted(lang.items()):
        for key in sorted(every - set(lines)):
            holders = ", ".join(sorted(c for c, other in lang.items() if key in other))
            problems.append(f"{key}: in {holders}, missing from {code}.json. Players in that language would read the key instead of the "
                            "text.")
    if "en_gb" in lang and "en_us" in lang:
        problems.extend(derive_en_us.differences())
    if "zh_tw" in lang and ("zh_cn" in lang or "zh_hk" in lang):
        import derive_chinese  # noqa: E402 (needs opencc, which CI installs)
        problems.extend(derive_chinese.differences())
    items = sorted(p.stem for p in (MOD / "items").glob("*.json"))
    for item in items:
        definition = read_json(MOD / f"items/{item}.json")
        for model in re.findall(r"\"model\":\s*\"mistinn:([a-z0-9_/]+)\"", json.dumps(definition)):
            if not (MOD / f"models/{model}.json").exists():
                problems.append(f"item {item}: its definition names the model {model}, which does not exist. It would show as the "
                                "purple-and-black cube.")
        for code in lang:
            if f"item.mistinn.{item}" not in lang[code] and f"block.mistinn.{item}" not in lang[code]:
                problems.append(f"item {item}: no name in {code}.json. Players would read item.mistinn.{item} instead.")
    for model in (MOD / "models").rglob("*.json"):
        for texture in re.findall(r"\"mistinn:([a-z0-9_/]+)\"", json.dumps(read_json(model).get("textures", {}))):
            if not (MOD / f"textures/{texture}.png").exists():
                problems.append(f"{model.relative_to(MOD).as_posix()}: names the texture {texture}, which does not exist. Purple and "
                                "black it is.")
    for block in sorted(p.stem for p in (MOD / "blockstates").glob("*.json")):
        # a wall sign is named after its sign, as the game does
        shown = block.replace("_wall_", "_") if "_wall_" in block and block.endswith("sign") else block
        for code in lang:
            if f"block.mistinn.{shown}" not in lang[code]:
                problems.append(f"block {block}: no name in {code}.json. Players would read block.mistinn.{shown} instead.")
    refs = sound_refs()
    files = sorted(str(p.relative_to(MOD / "sounds")).replace("\\", "/") for p in (MOD / "sounds").rglob("*.ogg"))
    for ref in sorted(refs - set(files)):
        problems.append(f"sounds/{ref}: named in a sounds.json, but the file is not there. The game would play silence and log a warning "
                        "nobody reads.")
    for file in sorted(set(files) - refs):
        problems.append(f"sounds/{file}: in the repository, named by no sounds.json. Either it plays somewhere, or it is only weight.")
    for file in credited(files):
        problems.append(f"sounds/{file}: not in CREDITS.md. Every sound here says where it came from; this one is keeping it to itself.")
    in_code = set(registered("MistinnSounds.java", r"register(?:Holder)?\(\s*\"([a-z0-9_.]+)\""))
    # (sounds.json also holds events registered elsewhere: the vanilla creatures' windups, the executions)
    in_json = set(read_json(MOD / "sounds.json"))
    for event in sorted(in_code - in_json):
        problems.append(f"sound event {event}: registered in MistinnSounds, missing from sounds.json. It would play nothing, very "
                        "reliably.")
    for entity in registered("MistinnEntities.java", r"register\(\s*\"([a-z0-9_]+)\""):
        for code in lang:
            if f"entity.mistinn.{entity}" not in lang[code]:
                problems.append(f"entity {entity}: no name in {code}.json. Death messages would say entity.mistinn.{entity}.")
    return problems


def locked(now):
    if not LOCK.exists():
        return ["config/names/locked.json is missing. Without it there is nothing to hold the names to: run with --update."]
    lock = read_json(LOCK)
    problems = []
    for kind, values in lock.items():
        if kind == "names":
            for code, keys in values.items():
                have = now["names"].get(code, {})
                for key, text in keys.items():
                    if key not in have:
                        problems.append(f"locked name {key} ({code}): removed. Players know this name; it does not get to quietly "
                                        "disappear.")
                    elif have[key] != text:
                        problems.append(f"locked name {key} ({code}): changed from {text!r} to {have[key]!r}. Players already know it by "
                                        "the first one.")
                for key in sorted(set(have) - set(keys)):
                    problems.append(f"new name {key} ({code}): not in the lock yet. Run --update and commit locked.json with it.")
            continue
        gone = sorted(set(values) - set(now.get(kind, [])))
        new = sorted(set(now.get(kind, [])) - set(values))
        what = "registry entry" if kind == "registry_entries" else kind[:-1].replace("_", " ") if kind.endswith("s") else kind
        problems += [f"locked {what} {v}: removed or renamed. Saves and players were counting on it. If that is truly meant, "
                     "run --update and let the diff say so." for v in gone]
        problems += [f"new {what} {v}: not in the lock yet. Run --update and commit locked.json with it." for v in new]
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
        print(f"\n{len(problems)} problem{'' if len(problems) == 1 else 's'}, each with its place above. For new ids and names, "
              "or a rename you truly mean: python config/names/check_names.py --update, then commit locked.json with the change.")
        sys.exit(1)
    print("names: ok")


if __name__ == "__main__":
    main()
