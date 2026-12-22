<div align="center">

**EN** | [繁中](../CODE_STYLE.md)

</div>

# Mistinn Code Style

The code style shared by every Mistinn project ([霧宿：追放 / Mistinn: Exile](https://github.com/keeiv/mistinn-exile) and its [NeoForge version](https://github.com/keeiv/mistinn-exile-neoforge), the [Mistinn Launcher](https://github.com/keeiv/mistinn-launcher), and every one after them). The NeoForge version keeps the Java rules here and the same Checkstyle configuration.

- Part one is the **common rules**, for every language.
- The parts after it are the **language rules**, which add to or tighten the common rules and never overturn them.

Every rule a tool can check is checked by CI; what no tool can see (whether a comment says _why_, for one) is read against this document in review. If a rule is unclear, or you think one should change, open an issue.

| Rule                                                                       | Mistinn: Exile                            | Mistinn Launcher                     |
| -------------------------------------------------------------------------- | ----------------------------------------- | ------------------------------------ |
| Indenting, line ends, control characters                                   | Checkstyle, `config/names/check_names.py` | `scripts/check_names.py`             |
| Formatting                                                                 | Checkstyle                                | rustfmt, Prettier                    |
| Comments: spacing, TODO, `/* */`, doc comments                             | Checkstyle                                | `scripts/check_comments.py`, Clippy  |
| Comments: no full stop on line comments, British spelling, no first person | Checkstyle | `scripts/check_comments.py`          |
| Locked names                                                               | `config/names/locked.json`                | `scripts/locked-names.json`          |
| File length: at most 600 lines a Java file                                 | `config/sizes/check_sizes.py`             |                                      |
| Deeper rules: lifetimes, death, messages, texts, tests                     | `config/depth/check_depth.py`             |                                      |
| AI disclosure, co-authors, art review                                      | `.github/workflows/contribution.yml`      | `.github/workflows/contribution.yml` |

## Part one: common rules

### 1. Files

- UTF-8 throughout, stored with LF in the repository (`.gitattributes` converts). Windows batch files (`.bat`) are the exception and keep CRLF.
- A newline at the end of every file, no whitespace at the end of a line (Markdown aside: two spaces there are a line break).
- One file does one thing. A Java file runs to at most 600 lines; when one gets there, move one of the things it does into a class of its own. The files that were already longer before this rule are listed in `config/sizes/oversized.json` and may only get shorter.
- No invisible control characters (C0 characters other than tab and newline, and DEL). They look fine in the source and show their true face on GitHub.
- At most one blank line in a row; no blank line just after a `{` or just before a `}`.

### 2. Indenting and line width

**Hand-written source is indented with tabs, shown four wide.** Continuation lines are tabs too, never padded with spaces.

These are the only exceptions, each because the format or the tool that writes it will not take a tab:

| Files                                                                     | Indent     | Why                                                                                                                                                                         |
| ------------------------------------------------------------------------- | ---------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| YAML (`.yml`, `.yaml`)                                                    | 2 spaces   | the YAML specification forbids tab indentation                                                                                                                              |
| JSON data and language files, `package.json`                              | 2 spaces   | the game's data files and npm write them this way; generated files are not edited by hand (the mod's own `fabric.mod.json` and mixin configs are hand-written and use tabs) |
| Lock files (`package-lock.json`, `Cargo.lock`) and anything a tool writes | as written | written by tools, never by hand                                                                                                                                             |
| Markdown                                                                  | spaces     | lists and code blocks line up on spaces                                                                                                                                     |
| Python, PowerShell                                                        | 4 spaces   | each community's own convention                                                                                                                                             |

The line width for each language is in its part (200 columns for Java, 140 for the rest). A tab counts as four columns.

### 3. Names

- Identifiers are plain English.
- **Use the world's own words.** The code is written after the story: `fallen`, `walker`, `hunter`, `salt` and `bell` each stand for something in the world; do not trade them for neutral words such as `deaths` or `currentPlayer`. Each project's CONTRIBUTING has the glossary.
- Whatever saves, players' folders and the interface talk through by name (ids, commands, events, data file names) is locked by each project's name check; renaming one takes an explicit `--update`, committed with the change.

### 4. Comments

Comments are written in **English**, for whoever maintains the code next: they say **why** the code does what it does, or what it **means in the world**, rather than putting the code into English.

**Spelling is British**: colour, behaviour, centre, grey, armour, favourite, licence (the noun). American spelling only where an outside API name forces it (`box.center()`, CSS's `color`).

**Line comments (`//`)**:

- A fragment starting in lower case, **with no full stop** at its end: `// the stone rises once the body has turned to smoke`
- A capital only for a proper noun at the start (Terra, Udasru, Rust Anchor, Windows, GitHub).
- Never an imperative (not `// Keep the origin...`, not `// Make sure...`).
- A space after `//`.
- Above the code it explains, indented as that code is.

**Doc comments** (Java's `/** */`, Rust's `///` and `//!`, JavaScript's `/** */`):

- Prose sentences; the first ends with a full stop or a colon and is short, because it is the summary.
- Written from the world's side ("the hunter", "the ground", "the player"), not from the code's.
- No `@param` or `@return` tags; what a parameter means goes into the sentence.
- Every type has one. Each language's part says what else must.

**No comment ever**:

- speaks in the first person (we, our, us, I): say "the mod's", "the launcher's", or leave the subject out;
- is a `/* */` block comment (doc comments aside);
- keeps a TODO, FIXME, XXX or HACK: what is left to do goes in an issue, where someone will see it;
- keeps a conversation with a tool, an edit history, a tool's name or a local folder path.

### 5. Text players read

- Text players see is written in Traditional Chinese first; each project adds its other languages (the mod also writes Japanese and British English, see its CONTRIBUTING).
- An error message says what happened and what the player can do, not the engineer's word for it ("the game may still be open; close it before restoring", not "EBUSY").

### 6. Check messages

The failure messages of CI and every check have one voice: **dry, a little sarcastic, and always exact**.

- They always give the file, the line, what is wrong, what it would cause and how to fix it.
- The sarcasm is aimed at the line of code, never at whoever wrote it.
- For example: "A TODO left in a comment. Comments like this tend to outlive their authors. Do it now, or open an issue where someone will actually see it."

### 7. Commits and pull requests

- Commit messages and PR titles take a Conventional Commits prefix and a short description in Traditional Chinese: `feat:`, `fix:`, `docs:`, `style:`, `refactor:`, `test:`, `ci:`, `chore:`.
- Branch names start with the same type (`feat/...`, `fix/...`, `style/...`). Nothing is pushed straight to `main`, and no branch but `main` stays on the remote.
- One commit per PR is preferred, merged by rebase so the history stays a straight line.
- A co-author trailer names only a person's GitHub account. An AI tool is not a co-author.
- The PR description follows the template: what changed, the related issue, AI assistance, art, and what was verified. Verification lists only what was really run and really looked at.

### 8. Deeper rules

The rules above are about how the code looks. These are about mistakes that **compile, pass review and are found by a player**. Each comes from a fault a Mistinn project had, or was one line away from. Put these questions to every new feature:

- **How long does it live?** Anything kept in memory needs someone whose job is to forget it. A singleplayer game opens world after world in one process, and a static collection does not empty itself: the last world's cooldowns and creatures walk into the next. Anything counted in game time is worse, for a new world's clock starts from nothing and an old mark may take days to pass.
- **What does death do to it?** Whatever is saved on a hunter either goes with them or stays, and the code says which. Either answer will do; no answer will not.
- **Can the other side be believed?** Every number, index, distance and item that came over the network is checked before it is used. The server decides; a client only asks. The other end may be another version, or may mean harm.
- **What if it stops halfway?** A player may leave, die, walk away or close the world at any moment. What was taken is owed until it is given; with nobody there, nothing is won and nothing is lost.
- **Who else is there?** Think of every feature as played by several: whoever did the work has a share. Some players cannot hear the sounds, some cannot bear a bright flash, and some find halfway through that it is too hard. Do not leave them there.
- **Does an old save still open?** The ids of saved data keep their names, a new field has a default, and old data that makes no sense falls back to it rather than keep a whole world shut.
- **Can the other edition follow?** Gold and Silver play together. Messages keep the same ids and layout on both, and what is used of a loader has its counterpart on the other.
- **Who hears of it when it fails?** No exception is swallowed. If it does not matter, a line says why not; if it does, it goes in the log, and the player sees what they can do.
- **Does the test run?** A test that no list names never fails. A fault put right leaves behind a test that would have failed before. When a number changes, the guide and the descriptions change with it.

What a tool can see is each project's deeper check (Exile's is in the next part); the rest is asked in review.

## Part two: Java (Mistinn: Exile)

Checked by `config/checkstyle/checkstyle.xml`, which `./gradlew build` runs.

- **Layout**: tabs, at most 200 columns. Every block has braces, `{` at the end of the line, one statement per line, one variable per declaration. A wrapped line starts with its operator. Array brackets go on the type (`String[] args`).
- **Imports**: one class per line, no `*`, no unused imports. Writing the full class name inline (`life.shizune.mistinn.x.Y`) is fine too.
- **Types**: always explicit; never `var`.
- **final and this**: method and constructor parameters are always `final`; fields are always reached through `this.`.
- **Javadoc**: every class, interface, enum and record has one, its first sentence ending in a full stop or a colon. No `@param` or `@return`.
- **Output**: no `System.out` in the main or client code; log through a logger.
- **Sides**: server logic in `src/main`, screens and animation in `src/client`, and shared code never refers to a client class. A mixin only where no event will do, with the smallest injection point and a note on why it is needed.

The deeper rules are checked by `config/depth/check_depth.py`, which CI runs before anything is compiled:

| Rule         | What it checks                                                                                                                                                                                                                                             |
| ------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Memory       | A static collection that remembers players, creatures or worlds is made with `Fleeting.byHunter()` or `Fleeting.inWorld()`, cleared on `SERVER_STOPPED`, or keyed weakly. One that truly has to outlive a world gives its reason in `kept.json`            |
| Death        | Saved data on a hunter has `.copyOnDeath()`, or a Javadoc that says death ends it                                                                                                                                                                          |
| Messages     | A number from a message is known to be in range before it picks an enum constant                                                                                                                                                                           |
| Texts        | Every translation key written whole in the code exists; a line takes the same arguments in every language; no lone `%` in a line with arguments                                                                                                            |
| Data files   | Whatever of the mod's a recipe, loot table or advancement names exists                                                                                                                                                                                     |
| Tiers        | An item whose id reads like iron, gold or diamond has a tier of its own in `Tiers`, and is not taken for plain metal                                                                                                                                       |
| Lists        | Every game test and every mixin is listed where it takes effect, and everything listed exists                                                                                                                                                              |
| Exceptions   | No empty `catch`; the server's thread never sleeps                                                                                                                                                                                                         |
| Company      | Salt and achievements for a kill go to everyone who had a hand in it (`Spoils`), not to the last blow; what is truly one hunter's says so in a comment above, with the word `alone`                                                                        |
| Keys         | No two of the mod's keys start out on the same one, for the game presses both; a shared one gives its reason in `shared_keys.json`                                                                                                                         |
| Hearing      | Every sound that is not music or a menu's has a subtitle, and the subtitle has its text                                                                                                                                                                    |
| Two editions | Every Fabric class in use is in `bridged.txt`, the ones Silver has a counterpart for                                                                                                                                                                       |
| Guide        | No file names a folder on somebody's own computer; a line of Python is at most 140 columns                                                                                                                                                                 |

The ids of saved attachments, of the messages between the editions, and of components, menus and block entities are held by `config/names/locked.json`.

## Part three: Rust (Mistinn Launcher)

Checked by `rustfmt.toml` (`cargo fmt --check`) and the `[lints]` in `Cargo.toml` (`cargo clippy -- -D warnings`); comments by `scripts/check_comments.py`, indenting by `scripts/check_names.py`.

- **Layout**: `hard_tabs = true`, at most 140 columns, left entirely to rustfmt.
- **Clippy**: the `all` and `pedantic` groups in full, every warning a failure. Where a rule truly has to give, `#[allow(...)]` goes on the smallest scope, with a line comment above it saying why.
- **Doc comments**: every file opens with `//!` saying what the module is. Every module-level function, struct, enum, constant and static, and every `pub fn` in an `impl`, has `///`. Test modules are exempt, but a test's name says what it checks (`backups_skip_unchanged_worlds_keep_five_and_restore`).
- **unsafe**: denied across the code; only the functions that call the Windows API opt in with `#[allow(unsafe_code)]`. Each `unsafe` block holds one unsafe operation, with `// SAFETY:` above it saying why it is sound. Nothing is leaked on purpose (`mem::forget` is denied).
- **Errors**: inside, `anyhow` with context (`.with_context(|| ...)`), in English, lower case, no full stop; errors shown straight to the player are in Traditional Chinese and end with a full stop.
- **Downloads and paths**: every download is checked by hash; file names and paths never use unchecked input; unpacking refuses paths that reach outside their folder.

## Part four: the web (HTML, CSS, JavaScript)

Checked by Prettier (`.prettierrc.json`), ESLint (`eslint.config.mjs`) and `scripts/check_comments.py`.

- **Layout**: tabs (`useTabs: true`), at most 140 columns, left to Prettier.
- **JavaScript**: `const` first, `let` only where a name is assigned again, never `var`. Text from outside goes in only through `textContent` or `createElement`, never into `innerHTML`.
- **Comments**: every file opens with `/** */` (in CSS `/* */`, continuation lines starting `*`) saying what the file is; every top-level function and module-level constant has a `/** */` doc comment. Notes inside a function are `//` fragments.
- **CSS**: the palette lives in variables on `:root`, and a colour used more than once is always a variable.

## Part five: scripts (Python, PowerShell)

- **Python**: four spaces, at most 140 columns. The file's docstring says what the script checks or makes, and how to run it.
- **PowerShell**: four spaces. A `.ps1` with Chinese in its paths or text is saved as **UTF-8 with a BOM**, or Windows PowerShell 5.1 reads it as mojibake.
- Text holding backslashes (Windows paths, regular expressions) is written through a file, never through a shell heredoc, `printf` or `python -c`, which turn sequences such as `\b` into control characters.

## Part six: editors

Every repository carries `.editorconfig`, `.gitattributes` and `.vscode/` settings, so opening the folder writes to this style without any setup. There is no `.clang-format`: it does not know these rules, and what it formats the checks then reject.
