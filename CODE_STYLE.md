<div align="center">

[EN](docs/CODE_STYLE.en.md) | **繁中**

</div>

# Mistinn Code Style

霧宿旗下所有專案（[霧宿：追放](https://github.com/keeiv/mistinn-exile)與它的 [NeoForge 版本](https://github.com/keeiv/mistinn-exile-neoforge)、[霧宿啟動器](https://github.com/keeiv/mistinn-launcher)，以及之後的每一個）共用的程式碼規範。NeoForge 版本沿用這裡 Java 的規則與同一份 Checkstyle 設定。

- 第一部分是**共同規範**，每種語言都適用。
- 第二部分起是**語言細則**，只補充或收緊共同規範，不推翻它。

每一條能用工具檢查的規則都交給 CI 檢查；工具查不到的（例如註解是不是在說「為什麼」），在審查時照這份文件看。規範有疑問、或覺得某條該改，請開 Issue。

| 規則                                         | 霧宿：追放                                | 霧宿啟動器                           |
| -------------------------------------------- | ----------------------------------------- | ------------------------------------ |
| 縮排、行尾、控制字元                         | Checkstyle、`config/names/check_names.py` | `scripts/check_names.py`             |
| 排版                                         | Checkstyle                                | rustfmt、Prettier                    |
| 註解：空格、TODO、`/* */`、文件註解          | Checkstyle                                | `scripts/check_comments.py`、Clippy  |
| 註解：行註解不加句號、英式拼字、不用第一人稱 | Checkstyle | `scripts/check_comments.py`          |
| 名稱鎖定                                     | `config/names/locked.json`                | `scripts/locked-names.json`          |
| 檔案長度：Java 檔最多 600 行                 | `config/sizes/check_sizes.py`             |                                      |
| 深層規範：資料的壽命、死亡、訊息、文字、測試 | `config/depth/check_depth.py`             |                                      |
| AI 標註、共同作者、美術審查                  | `.github/workflows/contribution.yml`      | `.github/workflows/contribution.yml` |

## 一、共同規範

### 1. 檔案

- 一律 UTF-8，倉庫裡存 LF（`.gitattributes` 負責轉換）。Windows 批次檔（`.bat`）例外，存 CRLF。
- 檔尾有換行，行尾沒有空白（Markdown 例外：行尾兩個空白在那裡是換行）。
- 一個檔案做一件事。Java 檔最多 600 行；長到這裡，就把其中一件事搬成自己的類別。這條規則出現前就超過的檔案列在 `config/sizes/oversized.json`，只能變短，不能變長。
- 不能有看不見的控制字元（Tab 與換行以外的 C0 字元、DEL）。它們在原始碼裡看起來沒事，到了 GitHub 上才露出原形。
- 連續空行最多一行；區塊的 `{` 之後、`}` 之前不留空行。

### 2. 縮排與行寬

**手寫的原始碼一律用 Tab 縮排，顯示寬度 4。** 對齊用的續行也是 Tab，不用空白補齊。

只有下面這些例外，原因都是格式本身或產生它的工具不允許 Tab：

| 檔案                                                        | 縮排     | 原因                                                                                                     |
| ----------------------------------------------------------- | -------- | -------------------------------------------------------------------------------------------------------- |
| YAML（`.yml`、`.yaml`）                                     | 2 個空白 | YAML 規格禁止 Tab 縮排                                                                                   |
| JSON 資料與語系檔、`package.json`                           | 2 個空白 | 遊戲的資料檔、npm 都這樣寫，產生後不手動改（模組自己的 `fabric.mod.json` 與 mixin 設定是手寫的，用 Tab） |
| 鎖定檔（`package-lock.json`、`Cargo.lock`）與工具產生的檔案 | 原樣     | 由工具產生，不手動改                                                                                     |
| Markdown                                                    | 空白     | 清單與程式碼區塊靠空白對齊                                                                               |
| Python、PowerShell                                          | 4 個空白 | 跟各自的社群慣例一致                                                                                     |

各語言的行寬上限寫在細則裡（Java 200 欄，其他 140 欄）。Tab 以 4 欄計算。

### 3. 命名

- 識別字用清楚的英文。
- **沿用世界裡的詞。** 程式是照著故事寫的：`fallen`、`walker`、`hunter`、`salt`、`bell` 都對應世界裡的一件事，不要換成 `deaths`、`currentPlayer` 這類中性詞。用語表見各專案的 CONTRIBUTING。
- 存檔、玩家資料夾與介面之間靠名字對話的東西（id、指令、事件、資料檔名）由各專案的名稱檢查鎖定，改名要明確執行 `--update` 並一起提交。

### 4. 註解

註解一律用**英文**，寫給之後維護的人看：說明**為什麼**這樣做，或這段程式在世界裡**是什麼意思**；不是把程式碼翻成英文。

**拼字用英式英文**：colour、behaviour、centre、grey、armour、favourite、licence（名詞）。只有被外部 API 名稱綁住時才用美式（例如 `box.center()`、CSS 的 `color`）。

**行註解（`//`）**：

- 一段小寫開頭的片語，結尾**不加句號**：`// the stone rises once the body has turned to smoke`
- 只有專有名詞放在開頭時大寫（Terra、Udasru、Rust Anchor、Windows、GitHub）。
- 不寫命令句（不要 `// Keep the origin...`、`// Make sure...`）。
- `//` 後面空一格。
- 放在它說明的程式上方，縮排與那行程式相同。

**文件註解**（Java 的 `/** */`、Rust 的 `///` 與 `//!`、JavaScript 的 `/** */`）：

- 寫成完整的散文句子，第一句以句號或冒號結尾，而且要短：第一句就是這個東西的摘要。
- 從世界那一側描述（「the hunter」「the ground」「the player」），不是從程式那一側。
- 不用 `@param`、`@return` 這類標籤；參數的意思寫進句子裡。
- 每個型別都有文件註解。各語言細則規定還有哪些東西必須有。

**所有註解都不可以**：

- 用第一人稱（we、our、us、I）。說「the mod's」「the launcher's」，或乾脆省略主詞。
- 用 `/* */` 區塊註解（文件註解以外）。
- 留下 TODO、FIXME、XXX、HACK。要做的事開 Issue，那裡才有人看得到。
- 留下與工具的對話、修改過程、工具名稱或本機資料夾路徑。

### 5. 給玩家看的文字

- 玩家看得到的文字用繁體中文為主，各專案再規定其他語言（模組另有日文與英式英文，見模組的 CONTRIBUTING）。
- 錯誤訊息要說清楚發生了什麼、玩家可以怎麼做，不用工程師的說法（例如「遊戲可能還開著，請先關掉遊戲再還原」，不是「EBUSY」）。

### 6. 檢查訊息

CI 與各種檢查的失敗訊息有固定的口吻：**冷淡、帶一點挖苦，但永遠精確**。

- 一定寫出檔案、行號、錯的是什麼、會造成什麼，以及怎麼修。
- 挖苦的對象是那一行程式碼，從來不是寫它的人。
- 例：「A TODO left in a comment. Comments like this tend to outlive their authors. Do it now, or open an issue where someone will actually see it.」

### 7. 提交與 Pull Request

- 提交訊息與 PR 標題用 Conventional Commits 前綴，加上簡潔的繁體中文：`feat:`、`fix:`、`docs:`、`style:`、`refactor:`、`test:`、`ci:`、`chore:`。
- 分支名以同樣的類型開頭（`feat/...`、`fix/...`、`style/...`）。`main` 不直接推送，倉庫上除了 `main` 不留其他分支。
- 一個 PR 最好一個提交，用 rebase 合併，保持歷史是一直線。
- 共同作者行（co-author trailer）只能列真人的 GitHub 帳號。AI 工具不是共同作者。
- PR 說明照模板填：做了什麼、相關 Issue、AI 輔助、美術素材、驗證結果。驗證結果只寫真的跑過、真的看過的東西。

### 8. 深層規範

前面幾條管的是程式碼的樣子。這一條管的是**編譯得過、審查看不出來、最後由玩家發現**的錯。每一條都來自霧宿真的犯過、或差一行就會犯的錯；寫新功能時先把這幾個問題問過一遍：

- **它活多久？** 任何記在記憶體裡的東西，都要有人負責忘記它。單機遊戲會在同一個程序裡打開一個又一個世界，靜態集合不會自己清空：上一個世界的冷卻、上一個世界的生物，會跟著進到下一個。用時刻計算的紀錄尤其危險，新世界的時鐘從零開始，舊紀錄可能要好幾天才過期。
- **死了以後呢？** 記在獵人身上又會存檔的東西，要決定死亡會不會帶走它，並且寫出來。兩種答案都可以，沒有答案不行。
- **對方說的可以信嗎？** 從網路來的每一個數字、索引、距離與物品都先檢查再用。伺服器決定結果，客戶端只能請求。另一端可能是不同版本，也可能不懷好意。
- **半路停下來會怎樣？** 玩家可能在任何一刻離線、死亡、走遠或關掉世界。扣了東西就要記得還欠什麼；沒有人在場，不算打贏，也不算打輸。
- **旁邊還有誰？** 每個功能都先想成好幾個人一起玩：誰出過力，誰就有份。也有人聽不到聲音、怕強光，或玩到一半才發現太難，不要讓他們只能停在那裡。
- **舊的存檔讀得進來嗎？** 存檔的 id 不改名；新增的欄位都有預設值，讀不懂的舊資料退回預設，不讓整個世界打不開。
- **另一個版本跟得上嗎？** 鎏金與霜銀要能連在一起。訊息的 id 與格式兩邊相同，用到的載入器介面要在另一邊有對應。
- **出錯時誰會知道？** 不吞掉例外。無關緊要的，用一行註解說明為什麼無關緊要；其他的記進紀錄檔，並讓玩家看得到自己能做什麼。
- **測試真的有跑嗎？** 沒列進清單的測試永遠不會失敗。修好一個錯，就留下一個在修好之前會失敗的測試。數字改了，手冊與說明也一起改。

工具查得到的部分由各專案的深層檢查負責（追放見下一部分），其餘在審查時照這份清單問。

## 二、Java（霧宿：追放）

由 `config/checkstyle/checkstyle.xml` 檢查，`./gradlew build` 會一起跑。

- **格式**：Tab 縮排，一行最多 200 欄。每個區塊都有大括號，`{` 放在行尾，一行一個敘述，一次宣告一個變數。換行時運算子放在下一行開頭。陣列括號跟著型別（`String[] args`）。
- **import**：一個類別一行，不用 `*`，不留沒用到的 import。行內寫完整類別名稱（`life.shizune.mistinn.x.Y`）也可以。
- **型別**：一律寫出明確的型別，不用 `var`。
- **final 與 this**：方法與建構子的參數一律 `final`；存取欄位一律寫 `this.`。
- **Javadoc**：每個類別、介面、列舉、record 都有 Javadoc，第一句以句號或冒號結尾。不用 `@param`、`@return`。
- **輸出**：主程式與客戶端程式不用 `System.out`，要記錄就用 logger。
- **分工**：伺服器邏輯放 `src/main`，畫面與動畫放 `src/client`，共用程式碼不引用客戶端類別。Mixin 只在沒有事件可用時才用，注入點盡量小，並寫明為什麼需要。

深層規範由 `config/depth/check_depth.py` 檢查，CI 在編譯之前就會跑：

| 規則     | 檢查什麼                                                                                                                                                                       |
| -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| 記憶     | 記著玩家、生物或世界的靜態集合，要用 `Fleeting.byHunter()` 或 `Fleeting.inWorld()` 建立、在 `SERVER_STOPPED` 清空，或以弱參照為鍵。真的要活得比世界久，把理由寫進 `kept.json` |
| 死亡     | 存在獵人身上的附加資料，要有 `.copyOnDeath()`，或在 Javadoc 裡說明死亡會結束它                                                                                                 |
| 訊息     | 訊息裡的數字在挑選列舉常數之前，先確認範圍                                                                                                                                     |
| 文字     | 程式裡完整寫出的翻譯鍵都存在；同一句話在每種語言的參數相同；帶參數的句子不留單獨的 `%`                                                                                         |
| 資料檔   | 配方、戰利品與進度提到的模組物品都存在                                                                                                                                         |
| 品級     | id 看起來像鐵、金、鑽石的物品，在 `Tiers` 有自己的品級，不會被當成普通的金屬製品                                                                                               |
| 清單     | 每個遊戲測試、每個 mixin 都列在讓它生效的檔案裡，列出的也都存在                                                                                                                 |
| 例外     | 沒有空的 `catch`；伺服器的執行緒不睡覺                                                                                                                                         |
| 同伴     | 打倒怪物的鹽與成就分給每個出過手的人（`Spoils`），不只給補最後一刀的人；真的只屬於一個人的，在上一行用註解寫明（含 `alone`）                                                   |
| 按鍵     | 兩個功能的預設按鍵不重複，遊戲會兩個都按下；刻意共用的，把理由寫進 `shared_keys.json`                                                                                          |
| 聽覺     | 音樂與介面以外的音效都有字幕，字幕的文字也存在                                                                                                                                 |
| 兩個版本 | 用到的 Fabric 介面都列在 `bridged.txt`，也就是霜銀有對應的那些                                                                                                                 |
| 指南     | 檔案裡沒有任何人電腦上的資料夾路徑；Python 一行最多 140 欄                                                                                                                     |

存檔的附加資料、兩個版本之間的訊息，以及元件、選單、方塊實體的 id，另由 `config/names/locked.json` 鎖定。

## 三、Rust（霧宿啟動器）

由 `rustfmt.toml`（`cargo fmt --check`）與 `Cargo.toml` 的 `[lints]`（`cargo clippy -- -D warnings`）檢查，註解另由 `scripts/check_comments.py` 檢查，縮排由 `scripts/check_names.py` 檢查。

- **格式**：`hard_tabs = true`，一行最多 140 欄。排版完全交給 rustfmt。
- **Clippy**：`all` 與 `pedantic` 兩組規則全開，任何警告都算失敗。真的需要放寬某一條時，在最小的範圍用 `#[allow(...)]`，上方用一行註解寫明原因。
- **文件註解**：每個檔案開頭有 `//!` 說明這個模組是什麼。模組層級的每個函式、結構、列舉、常數、static，以及 `impl` 裡的每個 `pub fn`，都有 `///`。測試模組不在此限，但測試的名字要讀得出它在檢查什麼（`backups_skip_unchanged_worlds_keep_five_and_restore`）。
- **unsafe**：整個程式碼禁止 `unsafe`，只有呼叫 Windows API 的函式用 `#[allow(unsafe_code)]` 個別打開。每個 `unsafe` 區塊只有一個不安全的操作，上方用 `// SAFETY:` 寫明為什麼安全。不刻意洩漏記憶體（`mem::forget` 禁用）。
- **錯誤**：內部用 `anyhow` 帶上下文（`.with_context(|| ...)`），英文、小寫開頭、不加句號；會直接顯示給玩家的錯誤用繁體中文，以句號結尾。
- **下載與路徑**：下載的檔案都核對雜湊值；檔名與路徑不使用未經檢查的輸入；解壓縮時拒絕指到資料夾外的路徑。

## 四、網頁（HTML、CSS、JavaScript）

由 Prettier（`.prettierrc.json`）、ESLint（`eslint.config.mjs`）與 `scripts/check_comments.py` 檢查。

- **格式**：Tab 縮排（`useTabs: true`），一行最多 140 欄，排版交給 Prettier。
- **JavaScript**：`const` 優先，需要重新指定時才用 `let`，不用 `var`。只用 `textContent` 或 `createElement` 放入外部來的文字，不把它們塞進 `innerHTML`。
- **註解**：每個檔案開頭用 `/** */`（CSS 用 `/* */`，續行以 `*` 開頭）說明這個檔案是什麼；每個頂層函式與模組層級的常數上方有 `/** */` 文件註解。函式裡的說明用 `//` 片語。
- **CSS**：調色盤放在 `:root` 的變數裡，重複出現的顏色一律用變數。

## 五、腳本（Python、PowerShell）

- **Python**：4 個空白縮排，一行最多 140 欄。檔案開頭的 docstring 說明這個腳本檢查或產生什麼，以及怎麼執行。
- **PowerShell**：4 個空白縮排。路徑或內容含中文的 `.ps1` 存成 **UTF-8 with BOM**，否則 Windows PowerShell 5.1 會讀成亂碼。
- 含反斜線的文字（Windows 路徑、正規表示式）用檔案寫入，不經過 shell 的 heredoc、`printf` 或 `python -c`，它們會把 `\b` 這類序列變成控制字元。

## 六、編輯器

每個倉庫都附上 `.editorconfig`、`.gitattributes` 與 `.vscode/` 設定，打開資料夾就照這份規範寫，不用自己調。不提供 `.clang-format`：它不懂這裡的規則，格式化後反而會被檢查擋下。
