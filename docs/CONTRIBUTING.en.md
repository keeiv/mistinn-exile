<div align="center">

**EN** | [繁中](../CONTRIBUTING.md)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../assets/logo/mistinn-wordmark-en-light.png">
  <img src="../assets/logo/mistinn-wordmark-en.png" alt="Mistinn: Exile" width="226">
</picture>

</div>

# Contributing

Bug fixes, features, tests, art and documentation are welcome. Contributors use forks and pull requests; maintainers may commit agreed changes to `main` directly.

## Scope

Small fixes, balance tweaks and documentation can go straight to a PR. New dependencies, save-format changes (player data, backpack contents, block entities), new core systems and changes to established rules (the death penalty, tier colours, grid rules) need an issue first that explains the purpose, compatibility and how old saves migrate.

## Before you start

- **Check the issues first.** Before building a feature, see whether someone has already said they are doing it in an issue, and whether a pull request for it has already been merged. If someone is on it, talk it over in that issue instead of doing it twice.
- **Bugs start as issues.** Open an issue with steps to reproduce. A fix sent as a pull request with no issue is not turned away, but it is looked at later.
- **Report typos in an issue.** Typos, punctuation and small wording slips go in an issue and the team fixes them together. Send a pull request only when a whole passage is wrong.

## Know the world first

The code here is written after the story. Names like `line.fallen()`, `line.walker()`, `home.lit()` and `seaReached()` are not arbitrary: each one stands for something in the world — the tillers who fell, the one walking the way now, a hub woken by three crystal cores, the moment the sea is seen. Reading only the code, it is easy to make a change that is right as code and wrong in the world: treating the fallen as a plain death counter, say, or lighting facilities in a homestead nobody has woken.

So before contributing gameplay, story, creatures, structures or anything a player sees:

- Read the README's sections on Story mode, Terra, the sky rifts and the Path of Longing, and the matching pages of the in-game hunter's guide.
- Play the part you are changing: fight that boss, walk that chapter, wake that hub.
- Check the glossary below for what a name you are touching means in the world.

When you change things:

- Name new classes, methods and variables with the world's words, not neutral stand-ins (do not rename `fallen` to `deaths` or `walker` to `currentPlayer`).
- Write comments that explain *why* in the world's terms, so the next person can read what the code means in the story.
- New story, lines and text must follow the established tone and setting, and must not borrow characters, lines, lyrics or names from other works.
- Dialogue should sound like one person talking to another: who is speaking, to whom and why must be clear, in whole sentences, without a string of dots and fragments for mood.
- Give a character a good name in Chinese, in English and in Japanese, each in its own right, never a word-for-word translation. No. 3412 has no gender: no "he" or "she" in any language.
- When unsure about a piece of the setting, ask in an issue before writing it.

| Word in the code | What it is in the world |
|---|---|
| hunter | a hunter, the player, dropped into the mist by Rust Anchor |
| salt | salt, the world's currency; on death it is left in a gravestone |
| bell | a golden bell: ring it to rest and set your respawn |
| keeper | a keeper, a boss holding a lighthouse or stronghold; the first is the Gloamkeeper (Snuffer in the code) |
| domain | a place of change: a Terra highland (TERRA) or a sky rift (RIFT) |
| tiller | a crystal tiller, a native of the Terra highlands |
| settlement / homestead | the tillers' settlement; once its hub is woken (`lit()`) it is every hunter's homestead |
| hub / cores | the hub at the settlement's middle, woken by three crystal cores |
| elder / crown | the Crown Elder, the dragon keeping the highland's heart and letting no one leave |
| drake | a crystal drake |
| siege | a crystal tide: lizards swarming a woken homestead by night |
| expedition / ground / layout | an expedition; its ground (a place the forebears left, a dimension of its own); the ground's layout (what stands there, where a party comes in and gets out, what is stocked) |
| cache / salvage | a container in a ground, searched one thing at a time; the forebears' salvage |
| commission / keeper / trust | one of Terra's commissions; the keeper who gives them (the elder, or the tiller who keeps the board when it is gone); the tillers' trust in the hunters (one for the whole world) |
| squall | a crystal squall, a storm of crystal grit over the highland |
| rift / herald / hound | a sky rift, a rift herald, a rift hound |
| path / line | the Path of Longing and how far it has come |
| walker | the tiller walking the way now (the next takes over each time one falls) |
| fallen | the tillers who fell, in the order they fell; when twelve have fallen the way is cut |
| sea / `seaReached()` | out of the highland, the sea seen: the way is walked (ended) |

## Horror and heavy content

> [!CAUTION]
> **Adding gore, suicide or jump scares without reason is strictly forbidden. Such content with no reason and no context will not be accepted.**

The horror, death and heavy themes in this work each have a place and a reason in the story. If your contribution includes such content:

- Say in the pull request where it comes in the story, why it must be there, and how it fits what is already established.
- Jump scares and sudden images or sounds must all keep to the content level in Mistinn Settings: none of them at Standard or Gentle.
- Heavy lines in the story come with a gentle version, and heavy story pictures go on the list left out at Gentle (see "What counts as heavy" below).
- Suicide and self-harm appear only where the story truly needs them: never describing methods or details, and never glorifying them.

### What counts as heavy

Whether a part of the story is heavy depends on what the reader sees and feels, not on the words it uses. Words like corpse, bone, coffin, slay or death are not heavy in themselves; a name like 憧憬的屍之道 (the Path of Longing) reads as a slightly over-the-top title, not as something heavy.

Three things are heavy:

1. **Death and wounds seen plainly**: the dead, blood and flesh, wounds, or the dead being handled, written or drawn so the reader can picture them.
2. **Staying inside someone giving themselves up**: a person harming or ending themselves, or giving up on living, with the telling left there and never turning.
3. **Fear coming for the reader**: something closing in, watching, remembering you, with no way out.

Not heavy: names and titles, game terms (execution, fracture, bleeding, necrosis), grief and missing someone, simply saying that someone died, and turns of the fourth wall made with warmth or a joke.

Gentle deals only with the parts of the story (story cards, the radio, the quotes on the death screen) that are one of these three:

- **Lines**: a gentle version under the same key with `.light`. The fact stays and the eye moves off it: say what happened, not what it looked like; the fourth wall stays, told so it does not frighten.
- **Pictures**: story pictures of the first kind are not shown at Gentle; the card keeps only its words. The list is `HEAVY` in `Haunting`.
- **Never changed**: the names of items, creatures, places, chapters, modes and achievements, item text, the bestiary and the guide.

## Using AI tools

**AI-assisted programming is allowed**, on these terms:

- **Say so.** Tick whether you used AI in the "AI assistance" part of the pull request description. CI fails an outside contributor's pull request that ticks neither.
- **AI is not a co-author.** A commit message's co-author trailers must not name an AI tool. CI checks that every co-author is a person's GitHub account: to credit a co-author, use their GitHub noreply address (`ID+login@users.noreply.github.com`).
- **You are responsible.** You need not understand every line an AI wrote, but what you send is yours: if it breaks something or does harm, the responsibility lies with whoever sent it.

**A pull request is merged only when it has no security issues**, whoever or whatever wrote it. Before sending one, check:

- The server does not trust the client: grid actions are requests, checked on the server (see `GridService`). New packets range-check every field on the server.
- Nothing duplicates items: code that moves items into or out of the grid takes the same amount from the source.
- File paths, URLs and commands never use unchecked input.
- New dependencies exist, are maintained and have no known high-risk advisories. Tools sometimes invent package names; verify before installing.

Comments are for future maintainers: say why the code does what it does; do not leave conversations with tools or edit history.

## Development setup

JDK 25; the Gradle wrapper downloads Gradle.

```powershell
git clone https://github.com/keeiv/mistinn-exile.git
cd mistinn-exile
.\build.ps1 build
```

Use `build.ps1` from OneDrive or non-ASCII paths; elsewhere `./gradlew build` works. The name check needs Python 3 (`build` runs it too).

### Editor settings

The repository carries its editor settings, so a fresh clone writes to the rules without any setup:

- `.editorconfig`: tabs or spaces, indent width, line limit, a final newline, no trailing whitespace. IntelliJ IDEA reads it natively, including the Java import, brace and wrapping rules; VS Code needs the EditorConfig extension.
- `.vscode/`: opening the folder suggests the Java, Checkstyle and EditorConfig extensions; Checkstyle reads the same `config/checkstyle/checkstyle.xml` CI uses and marks what CI would reject as you type. Java auto-formatting is off, so it cannot swap tabs for spaces by its own defaults.
- In IntelliJ IDEA, the CheckStyle-IDEA plugin can point at the same `config/checkstyle/checkstyle.xml`.
- `.gitattributes`: text is stored with LF and checked out the way each system likes; pictures, sounds and models are never treated as text.

There is deliberately no `.clang-format`: it does not know this project's Java rules (200 columns, operators at the start of a wrapped line), and what it formats Checkstyle then rejects.

## Code and assets

Code is written to the **[Mistinn Code Style](CODE_STYLE.en.md)** shared by every Mistinn project: the common rules and the Java rules are there, and only what is this project's own is listed below.

- Clear English names; comments and doc comments in English.
- Player-facing text lives in `assets/mistinn/lang`. Write it in `zh_tw.json`, `en_gb.json` and `ja_jp.json`; `en_us.json` comes from `config/lang/derive_en_us.py`, and `zh_cn.json` and `zh_hk.json` from `config/lang/derive_chinese.py`. Gear gets a two-line story (`.lore.1`, `.lore.2`).
- Server logic in `src/main`, screens and animation in `src/client`; shared code never references client classes.
- Use a mixin only when no event fits; keep injection points small and say why.
- New items get a tier in `Tiers`, a footprint in `ItemSizes`, and a place in the creative tab.
- Textures, models and sound follow the [art standards](#art-standards) below.

## Art standards

### Sources

- **Original work only.** No textures, models, sounds or music taken from other games, resource packs or the web.
- **Art that is seen and art that is heard have different rules.**
  - **Art that is seen is held to the stricter one: nothing AI-generated.** That covers images, textures and models, whatever the generator.
  - **Art that is heard may be generated, but it has to be listened to first.** Music, sound effects and voices all follow the same rules: see [Generated sound](#generated-sound) below.
- **Art made by a program is judged case by case.** Art drawn or synthesised step by step by a script (`.py` and the like) is accepted or not by the developers and the core team on how it turns out and how it looks. There is no formal standard for looks; the team's judgement decides.
- Sound effects may be made from verified CC0 recordings. When you use third-party material that [NOTICE](../NOTICE) does not list yet, add its name, author, licence and address there; your own work needs no entry.
- Commit finished files only (PNG, OGG, JSON); keep working files (project files, generator scripts, layered images) outside the repository.

### Generated sound

Music, sound effects and voices all follow the same rules.

- Sound made with a generative model may be submitted. **The art team listens to every piece and decides whether it goes in.** There is no formal standard for how it sounds; their judgement on hearing it decides. It goes the way of all other art and is merged once approved: see [Review](#review).
- Whoever submits it describes every piece of music and every sound exactly in the pull request:
  - **Mood**: what the player is meant to feel; for music also how that changes from beginning to end, at which second it turns, and why. "Epic" or "sounds great" is not a description.
  - **Use**: where in the game it plays, and whether it loops.
  - **The sound itself**: for music, its tempo, metre, key, main instruments and sections; for an effect or a voice, who or what makes it and what it is put together from.
  - **How it was made**: the model or service and its version, the full prompt, which recording it was if a reference was given, and every cut and treatment made afterwards.
- A piece is turned away if it cannot be explained, if it sounds like an existing work or a real person, or if the service's terms do not allow it to be published under this project's licence.
- Sound made by the developers and the development team themselves needs neither the description nor the listening.

### Item and block textures

- Follow vanilla: each part outlined in its own darkest tone, light from the upper left, 4–5 tones per material; held models are vanilla extruded sprites.
- Tier colours are fixed: N rust brown, I grey, II green, III blue, IV purple, V gold, VI red.
- Textures are square; only animated textures with a `.mcmeta` may be strips.

### Models

- New creatures get models of their own, not a vanilla mob with a new texture.
- New creatures get a spawn egg: a place in `SpawnEggs`, an icon and a name. `MistinnSpawnEggsTest` turns away one without.
- A Java block model spans -16 to 32 (at most 3×3×3 blocks), and each element turns about one axis in 22.5° steps; bigger facilities are split into several blocks (the hub and its spire, the three-piece relay pylon).
- The crystal tillers' facilities use off-white panels `#d9dcd5`, dark grey frames `#40454c`, yellow-and-black hazard `#e3b437`/`#24272b` and crystal teal `#62e3d2`. Hazard stripes go on edges and floors, not stacked row after row up a wall.
- Parts that light up have a lit and a dark texture, switched by the block's `lit` state.

### Story cards, the guide and sound

- Story cards are 320×180 opaque RGB pixel art, with ordered (Bayer) dithering for fog, sky and soft light, and the bottom 50 pixels kept calm for subtitles.
- A guide page fits in 16 lines at 128 pixels wide.
- Sound is OGG: positional effects in mono, music in stereo and seamlessly looping. Every sound event except music has a subtitle.

### Review

- **Every piece of art from contributors outside the developers and the core team is reviewed by hand by the developers and the core team.** When a pull request carries art, the Art review check blocks the merge until a team member approves the pull request at its latest commit; anything pushed after the approval needs approving again.
- Attach in-game screenshots of the art to the pull request; for a facility that lights up, one lit and one dark.
- **Approved:** the code and the art are merged together.
- **Not approved:** if the code passes review, the code alone is merged. A developer takes the art out of the pull request; it is then left to the core team, or you may send a fix in a new pull request within 14 days. Keep "Allow edits by maintainers" ticked on your pull request so the art can be taken out.

## Tests

```powershell
.\build.ps1 runClientGameTest
```

The client game test opens a real game window, plays weapon swings, resting and respawning at a bell, death and graves, the grid inventory and tiers, and saves screenshots to `build/run/clientGameTest/screenshots`. Every check must pass; when you change what is on screen, look at the screenshots. New features add observable checks (which cell an item landed in, what survived death), not only screenshots.

On every pull request CI starts the game twice for real (`.github/workflows/boot.yml`), and both must pass. **Server boot** starts a dedicated server with the mod on it and no client anywhere, and runs the second half of the server tests, while `Build` runs the first, so each test runs exactly once (`TestHalves`); shared code that reaches for a client-only class fails here (locally: `.\build.ps1 runGameTest`). **Client boot** starts the game on a machine with no screen and no graphics card (SDL opens the window off screen, Mesa draws in software), and runs the short `MistinnSmokeTest`: the game opens, a world is made, a creature in it is seen (locally: `.\build.ps1 runClientGameTest -PonlyTest=MistinnSmokeTest`). On a failure, the logs, crash reports and screenshots are attached to that run's artifacts.

Playing with friends is normally tested over a direct connection: the room test logs guests in from this computer and checks the invite and the room key. To test it through the real relay as well (needs the internet), add `-PliveRelay`; the test then installs e4mc and logs guests in from outside through the relay:

```powershell
.\build.ps1 runClientGameTest -PonlyTest=MistinnRoomTest -PliveRelay
```

Photos for the README and the website are staged in the game with photo mode:

```powershell
.\build.ps1 runClientGameTest -PphotoMode
```

To reshoot only some scenes, add `-PphotoSet=`, for example `-PphotoSet=death,executions` (choices: `title`, `places`, `hunter`, `structures`, `lighthouse`, `death`, `executions`, `story`, `inventory`).

Photo mode adds Sodium and Iris and shoots each scene at 1920×1080 on the highest settings into `build/run/clientGameTest/photos`. The shader pack is not shipped; put Meridian or Complementary Reimagined r5.9.3 in `build/run/clientGameTest/shaderpacks` and enable it in `config/iris.properties` in the same run folder.

### The developer world

The quickest way to try something by hand is the Mistinn Developer World: Create New World → **Free exploration** → the **World** tab → set the world type to "Mistinn Developer World". Nothing happens there by itself; you call up whatever you want.

- Press `F8` for the developer panel, or use the command directly: `/dev <page> <tool> [count]`. Right-click a line on the panel to copy its command.
- The galleries round the spawn point hold every creature, block, item and building in the mod. Right-click one to take it.
- With the crosshair on a creature or a block, its details are shown at the right of the screen, and each blow you deal shows its damage.

New creatures, blocks, items, skills, feats and lines of the story appear on the panel and in the galleries by themselves, with nothing to register, and are listed on the New page the next time an old developer world is opened. **A new system** adds its own tools: one entry through `DevCatalog.page(...)` and one line for its name (`dev.mistinn.tool.<id>`). `MistinnDevWorldTest` presses every tool once.

## Checks

Run `.\build.ps1 build` before committing. CI runs `./gradlew build` on Linux with JDK 25 (only the first half of the server tests, `-PtestHalf=first`), and starts the server and the game once each (see Tests); the full client game test suite is long and runs locally.

Every pull request also has three checks that must pass:

- **Art review**: art from contributors outside the developers and the core team passes only once a team member has approved the pull request at its latest commit. A change touching more files than can be listed always goes to a person.
- **AI disclosure**: for contributors outside the developers and the core team, one box under "AI assistance" in the description is ticked.
- **Co-authors**: every co-author named in the commit messages is a person's GitHub account.

`build` also runs the code and comment style check (Checkstyle; the rules are in `config/checkstyle/checkstyle.xml`), and any one broken rule fails it: tabs for indentation, braces on every block, one statement a line, at most 200 columns; `final` parameters, no unused imports or locals; a Javadoc on every type whose first sentence ends in a full stop or a colon, a space after `//` and no full stop at the end of a line comment, comments in British English (colour, behaviour, centre, grey) and never in the first person (we, our, us), and no TODO left in a comment. To run only the style check: `.\build.ps1 checkstyleMain checkstyleClient checkstyleGametest`.

### Fixed names and files

CI's first step is the name check (`config/names/check_names.py`), and any one broken rule fails it:

- **Consistent files**: resource paths use only lower-case letters, digits, `_`, `-` and `.`; every language file holds exactly the same keys; every item has its item model and every texture a model names exists; every item, block and creature has a name in every language; every sound file `sounds.json` names exists, and every sound file is named in a `sounds.json`.
- **The lock** (`config/names/locked.json`): the ids saves and players depend on, and the names players know, do not change. That is the ids of items, blocks, creatures, sound events, attachments, network messages, components, menus, block entities and data files (recipes, loot tables, advancements, world generation), the mod's class names, and in every language the names of items, blocks, creatures, places, chapters, modes, skills and achievements. A locked id may not disappear or be renamed, a locked name's text may not change, and anything new must be added.

To add something new, or when a rename is truly meant, run `python config/names/check_names.py --update` and commit `locked.json` with the change; the pull request's diff then shows exactly what was renamed or removed. To run only the name check: `python config/names/check_names.py`.

### File length

After the name check comes the length check (`config/sizes/check_sizes.py`): a Java file under `src/` runs to at most 600 lines. The files that were already longer before this rule are listed in `config/sizes/oversized.json` with the length they had, and may only get shorter. When you split one below 600 lines, or shorten it, run `python config/sizes/check_sizes.py --update` so the list follows; it never adds a file or raises a mark.

### Deeper check

Then comes the deeper check (`config/depth/check_depth.py`), for mistakes that compile and still go wrong in a player's hands: static data that outlives its world, saved data that does not say what death does to it, numbers from the network used unchecked, arguments that differ between languages, and tests and mixins no list names. The rules and the reasons are under "Deeper rules" in [CODE_STYLE.en.md](CODE_STYLE.en.md). To run it: `python config/depth/check_depth.py`.

### The READMEs

Last comes the README check (`config/readme/check_readme.py`): `README.md` and `docs/README.en.md` have the same sections, the same pictures and tables of the same length, and every link within a page leads somewhere. Change one, and change the other with it. To run it: `python config/readme/check_readme.py`.

### About the check messages

The tone of CI's messages may be hard for some people to accept.

This is the project's style, and it is not going away because someone dislikes it. Every message names the file, the line, what is wrong and how to fix it; the jab is always aimed at the line of code, never at whoever wrote it. The maintainers get the very same words.

**If you cannot stand this tone, please do not contribute to this project.** That is not said in anger; we simply will not blur the messages to keep everyone comfortable.

**If you truly love this project, and a message is wrong, unclear, or crosses the line from the code to the person, open an issue and tell us.** Include the message and your reasons; if they hold, we change it.

## Commits and pull requests

Commit messages and PR titles use Conventional Commits prefixes with a short Traditional Chinese summary: `feat:`, `fix:`, `docs:`, `style:`, `refactor:`, `test:`, `chore:`. A PR follows the template: the problem and the new behaviour, the related issue, AI assistance, art, and how it was verified (tests run, screenshots checked). Save-format changes explain compatibility and migration.

Commit only files related to the change. Never commit `build/`, `run/`, `.gradle/`, test worlds or any keys.

## Releases

Versions are numbered 1.2.x from the nether reactor on: the automatic release only counts the last number up, the first two change only by hand for an update large enough to be named, and `config/release/plan_release.py` refuses anything below 1.2.0.

Every 20 commits on `main` a version is released by itself (`.github/workflows/auto-release.yml`): a pull request "chore: 版本 X.Y.Z" that changes only the version is opened, merges once its checks pass, and is then tagged and released. A version merged by hand is tagged the same way. To release sooner, run Auto release from the Actions tab with `now` ticked. This needs a `RELEASE_TOKEN` secret: a fine-grained token for this repository alone, with Contents and Pull requests read and write (GitHub runs no checks on a pull request opened with a workflow's own token).

Pushing a tag `vX.Y.Z` builds that commit and publishes the mod's JAR as a GitHub Release, with the changes since the last one. Before publishing, the same commit goes through the name check, the build and both boot tests again, and the JAR must carry the tag's version inside; if anything fails, nothing is published, and the launcher never picks up a broken release. To release by hand, run the full client game test locally (the release runs only the short boot tests), then set `version` in `gradle.properties` to the version being released and merge that to `main` through a PR; without a `RELEASE_TOKEN`, tag `main` and push the tag yourself. The tag must match `version`, or the release fails.

After a release, the [launcher](https://github.com/keeiv/mistinn-launcher) brings out a build with the new mod embedded within the hour. With a `LAUNCHER_DISPATCH_TOKEN` secret in this repository (a token that may run the launcher repository's workflows), it is told the moment the release is out.

## Reporting problems

Open a GitHub issue for bugs and typos, with the Minecraft and mod versions, steps to reproduce and `logs/latest.log`. Players may also report on the [MoriTeahouse site](https://moriteahouse.shizune.life/account).

## License

The current version is **AGPL-3.0-only** by **Keeiv**. See [LICENSE](../LICENSE) and [NOTICE](../NOTICE). New contributions use the same license and keep contributors' copyright notices. The project's original textures, models and synthesized sounds share the code's license. See [NOTICE](../NOTICE) for third-party material.
