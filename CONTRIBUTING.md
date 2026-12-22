<div align="center">

[EN](docs/CONTRIBUTING.en.md) | **繁中**

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/logo/mistinn-wordmark-light.png">
  <img src="assets/logo/mistinn-wordmark.png" alt="霧宿：追放" width="220">
</picture>

</div>

# 貢獻指南

本專案接受錯誤修復、功能、測試、美術與文件更新。一般貢獻使用 Fork 與 Pull Request；維護者可依已確認的變更範圍直接提交至 `main`。

## 變更範圍

局部修正、數值調整與文件更新可直接提交 PR。新增依賴、改變存檔格式（玩家資料、背包內容、方塊實體）、新增核心系統，以及改變既有玩法規則（死亡懲罰、品級顏色、格子規則）的變更，應先以 Issue 說明目的、相容性與存檔遷移方式，再進行實作。

## 開工之前

- **先看 Issue。** 動手做新功能前，先到 Issue 確認有沒有人已經說要做，並看看有沒有同樣內容的 PR 已經合併。有人在做的話，請在那個 Issue 留言協調，不要重複做。
- **錯誤先開 Issue。** 發現錯誤請開 Issue 描述重現方式。沒有對應 Issue、直接送來的修正 PR 不會被退回，但會延後查看。
- **錯字請用 Issue 告訴我們。** 錯字、標點與小地方的用詞請直接開 Issue，由團隊一起修。只有真的整大段文字都錯的時候，才送 PR。

## 先讀懂世界觀

這個專案的程式是照著故事寫的。`line.fallen()`、`line.walker()`、`home.lit()`、`seaReached()` 這些名字不是隨手取的，每一個都對應世界裡的一件事：倒下的族人、現在接著走這條路的人、被三顆晶核喚醒的樞紐、看見海的那一刻。只看程式碼，很容易做出「程式上沒錯、世界裡不對」的修改，例如把倒下的人當成單純的死亡次數，或在沒有點亮的家園裡讓設施發光。

所以在貢獻玩法、劇情、生物、結構或任何玩家看得到的內容之前，請先：

- 讀 README 的故事模式、泰拉、空裂與「憧憬的屍之道」等段落，以及遊戲內追獵者手冊的對應頁面。
- 實際玩過你要改的那一段：打過那隻首領、走過那段章節、點亮過那座樞紐。
- 對照下面的用語表，確認你改的名字在世界裡指的是什麼。

改動時：

- 新的類別、方法與變數沿用世界裡的詞，不要換成中性的通用詞（例如不要把 `fallen` 改成 `deaths`、把 `walker` 改成 `currentPlayer`）。
- 註解用世界裡的說法解釋「為什麼」，讓下一個人讀得出這段程式在故事裡的意思。
- 新的劇情、台詞與文字要接得上既有的語氣與設定；不要引用其他作品的角色、台詞、歌詞或名稱。
- 拿不準某個設定時，先開 Issue 問，不要先寫再說。

| 程式裡的詞 | 世界裡的意思 |
|---|---|
| hunter | 追獵者，被鏽錨站投放進霧裡的玩家 |
| salt | 鹽，世界的貨幣；死亡時化為殘香（residue），留在墓碑（gravestone） |
| bell | 金鐘，敲響後在旁邊歇息、設定重生點 |
| keeper | 燈守，守在燈塔與據點的首領，第一位是熄燈人（Snuffer） |
| domain | 生態系領域：泰拉高地（TERRA）與空裂（RIFT） |
| tiller | 晶耕族，泰拉高地的原住民 |
| settlement / homestead | 晶耕族的聚落；樞紐被喚醒（`lit()`）後成為所有追獵者的家園 |
| hub / cores | 聚落中央的樞紐，要三顆晶核才會醒 |
| elder / crown | 晶冠古龍，守著高地巢心、不讓人離開的龍 |
| drake | 晶龍 |
| siege | 晶潮，晶蜥在夜裡成群撲向點亮的家園 |
| expedition / ground / layout | 遠征；遠征的地圖（祖先留下的地方，每張一個維度）；地圖的佈局（地形、隊伍進來與撤出的地方、放進去的東西） |
| cache / salvage | 遠征裡要一件一件搜的容器；祖先的物資（遠征物資） |
| commission / keeper / trust | 泰拉的委託；發委託的看守人（長老，長老不在時是接手的晶耕族）；晶耕族對追獵者的信任（整個世界共用） |
| squall | 晶嵐，高地上的晶屑風暴 |
| rift / herald / hound | 空裂、裂隙使者、裂隙獵犬 |
| path / line | 「憧憬的屍之道」這條路，以及它的進度 |
| walker | 現在接著走這條路的族人（每倒下一位就換下一位） |
| fallen | 依倒下順序記下的族人；十二人都倒下，路就斷了（cut） |
| sea / `seaReached()` | 走出高地、看見海，路走完了（ended） |

## 恐怖與沉重內容

> [!CAUTION]
> **絕對禁止無故添加血腥、自殺與跳臉內容。沒有理由、沒有上下文的這類內容，一律不會被接受。**

這個作品裡的恐怖、死亡與沉重的題材，每一段都有它在故事裡的位置與動機。若你的貢獻包含這類內容：

- 在 PR 說明它出現在故事的哪裡、為什麼必須在那裡，以及它和既有設定的關係。
- 跳臉、突發的畫面與音效，都要遵守「霧岸設定」的內容強度：在「一般」與「輕鬆」下都不出現。
- 劇情裡沉重的描述要附上輕鬆版，沉重的劇情插畫要列進輕鬆下不放的名單（見下方「什麼算沉重」）。
- 自殺與自殘只在故事確實需要時出現：不描寫方法與細節，也不美化。

### 什麼算沉重

判斷一段劇情沉不沉重，看的是讀的人會看見、感覺到什麼，不是用了哪些字。「屍」「骨」「棺」「斬」「死」這些字本身不沉重；像「憧憬的屍之道」這樣的名字，讀起來是帶一點中二的稱號，也不沉重。

沉重的是這三種：

1. **看得見的死與傷**：遺體、血肉、傷口，或遺體被處理的樣子，寫得或畫得讓人想像得到。
2. **停在放棄自己裡**：一個人傷害自己、結束自己或放棄活下去，敘述就停在那裡，沒有轉身。
3. **衝著讀的人來的恐懼**：有東西逼近、盯著、記得你，而你逃不開。

不算沉重的：名字與稱號、玩法用語（處決、骨折、出血、壞死）、哀傷與思念、只是說到有人死了、帶著溫度或玩笑的第四面牆。

「輕鬆」只處理劇情（劇情卡、無線電、死亡畫面的引言）裡屬於這三種的部分：

- **描述**：同一個鍵加上 `.light` 寫輕鬆版。事實不變，鏡頭移開：說發生了什麼，不寫它的樣子；第四面牆留著，換成不嚇人的說法。
- **插畫**：屬於第一種的劇情插畫，在「輕鬆」下不放，劇情卡只留文字。名單在 `Haunting` 的 `HEAVY`。
- **不改的**：物品、怪物、地點、章節、模式與成就的名稱，物品說明、圖鑑與手冊。

## 使用 AI 工具

**AI 輔助寫程式是允許的。** 條件如下：

- **要標註。** 在 PR 說明的「AI 輔助」欄勾選有或沒有使用 AI。外部貢獻者的 PR 沒有勾選，CI 不會通過。
- **AI 不是共同作者。** 提交訊息結尾的共同作者行（co-author trailer）不能列 AI 工具。CI 會檢查每一個共同作者都是真人的 GitHub 帳號：要列共同作者，請用對方 GitHub 的 noreply 信箱（`ID+帳號@users.noreply.github.com`）。
- **責任在你身上。** 我們不要求你讀懂 AI 寫出的每一行，但你送出的內容由你負責：出了問題、造成損害，責任歸屬在送出的人。

**Pull Request 必須沒有安全隱患才會合併。** 不論程式出自誰、用什麼工具寫，只要審查或 CI 發現問題，修好之前都不會通過。送出之前請確認：

- 伺服器不信任客戶端：格子背包等操作，客戶端只送出請求，所有檢查都在伺服器端完成（參考 `GridService`）。新的網路封包必須在伺服器端檢查每個欄位的範圍。
- 不會產生物品複製：任何把物品移進或移出格子背包的程式，都要確認來源確實扣除了同樣的數量。
- 檔案路徑、網址與指令不使用未經檢查的輸入。
- 新增的依賴是真實存在、仍在維護、沒有已知高風險通報的套件。工具有時會給出不存在的套件名稱，安裝前請自己查證。

註解寫給之後維護的人看：說明程式為什麼這樣做，不要留下與工具的對話或修改過程。

## 開發環境

需要 JDK 25；Gradle 由專案內的 wrapper 下載。

```powershell
git clone https://github.com/keeiv/mistinn-exile.git
cd mistinn-exile
.\build.ps1 build
```

原始碼放在 OneDrive 或含中文的路徑時使用 `build.ps1`；其他路徑可以直接使用 `./gradlew build`。名稱檢查需要 Python 3（`build` 會一併執行它）。

### 編輯器設定

倉庫已附上編輯器設定，拉下來打開就照規範寫，不用自己調：

- `.editorconfig`：Tab 或空白、縮排寬度、一行上限、檔尾換行、去掉行尾空白。IntelliJ IDEA 內建支援，並從同一份檔案讀取 Java 的 import、大括號與換行規則；VS Code 裝 EditorConfig 擴充套件。
- `.vscode/`：打開資料夾時會建議安裝 Java、Checkstyle 與 EditorConfig 擴充套件；Checkstyle 直接讀 CI 用的 `config/checkstyle/checkstyle.xml`，寫的當下就標出 CI 會擋的地方。Java 的自動格式化是關掉的，以免它照自己的預設把 Tab 換成空白。
- IntelliJ IDEA 可以裝 CheckStyle-IDEA 外掛，指向同一份 `config/checkstyle/checkstyle.xml`。
- `.gitattributes`：文字檔在倉庫裡一律存成 LF，取出時依各自的系統轉換；圖片、聲音與模型不會被當成文字處理。

`.clang-format` 刻意沒有提供：它不懂這裡的 Java 規則（例如一行 200 欄、換行時運算子放在下一行開頭），格式化後反而會被 Checkstyle 擋下。

## 程式碼與素材

程式碼的寫法照霧宿旗下所有專案共用的 **[Mistinn Code Style](CODE_STYLE.md)**：共同規範與 Java 細則都在那裡，下面只列這個專案自己的事。

- 類別、方法與變數使用清楚的英文命名；註解與文件字串一律用英文。
- 玩家看得到的文字放在 `assets/mistinn/lang`，親手寫進 `zh_tw.json`、`en_gb.json`、`ja_jp.json`；`en_us.json` 由 `config/lang/derive_en_us.py` 產生，`zh_cn.json`、`zh_hk.json` 由 `config/lang/derive_chinese.py` 產生。裝備附兩行故事描述（`.lore.1`、`.lore.2`）。
- 伺服器邏輯放在 `src/main`，畫面與動畫放在 `src/client`；不要在共用程式碼引用客戶端類別。
- [NeoForge 版本](https://github.com/keeiv/mistinn-exile-neoforge)的原始碼從這裡同步過去，它用一層 platform 提供和 Fabric API 同樣的類別。用到新的 Fabric API 類別或方法時，NeoForge 那邊也要補上對應的 platform 類別；mixin 的目標方法若被 NeoForge 改過，要在它的同步腳本加修補（見那邊的貢獻指南）。
- Mixin 只在找不到事件可用時使用，注入點盡量小，並寫明為什麼需要。
- 新物品要在 `Tiers` 給定品級、在 `ItemSizes` 給定佔格，並加進創造模式分頁。
- 貼圖、模型與聲音照下面的[美術規範](#美術規範)。

## 美術規範

### 來源

- **只收原創。** 不接受從其他遊戲、材質包或網路取得的貼圖、模型、音效與音樂。
- **AI 生成的美術完全禁止。** 這包括圖像、模型貼圖、音樂、音效與語音，例如 Suno 這類生成音樂的服務，以及各種圖像生成器。
- **用程式產生的素材視情況而定。** 用 `.py` 等腳本一筆一筆畫出來、合成出來的素材，由開發者與主創團隊依實際效果與美觀度決定收不收。美觀度沒有正式標準，以團隊判斷為準。
- 音效可用已查證的 CC0 錄音製作，使用的錄音與配樂逐檔記在 [CREDITS.md](CREDITS.md)。
- 只提交成品（PNG、OGG、JSON），繪製用的原始檔（專案檔、產生腳本、分層圖）不要放進倉庫。

### 物品與方塊貼圖

- 畫風照原版：每個部件用自己最深的顏色描邊，光從左上方打，每種材質 4～5 個色階；手持模型使用原版的擠出式像素圖。
- 品級顏色固定：N 鏽褐、I 灰、II 綠、III 藍、IV 紫、V 金、VI 紅。
- 貼圖一律是正方形；只有附 `.mcmeta` 的動畫貼圖可以是長條。

### 立體模型

- 新生物要有自己的模型，不接受直接換原版生物的貼圖。
- Java 方塊模型的範圍是 -16～32（最多 3×3×3 格），每個方塊只能沿一個軸、以 22.5 度為單位旋轉；更大的設施拆成多個方塊（例如樞紐與尖塔、三段式中繼塔）。
- 晶耕族設施的配色：灰白面板 `#d9dcd5`、深灰骨架 `#40454c`、黃黑警示 `#e3b437`／`#24272b`、晶光青綠 `#62e3d2`。警示條只用在邊緣與地面，不要一層層疊在牆上。
- 會亮的部分要有亮、暗兩張貼圖，跟著方塊的 `lit` 狀態切換。

### 故事字卡、手冊與聲音

- 故事字卡是 320×180、不透明的 RGB 像素畫，霧、天空與柔光用有序（Bayer）抖色，底部 50 像素要留給字幕，不放重要細節。
- 手冊每頁在 128 像素寬內不超過 16 行。
- 聲音一律 OGG。有位置的音效用單聲道；配樂用立體聲、可以無縫循環。配樂以外的音效事件都要有字幕。

### 審查流程

- **開發者與主創團隊以外的貢獻者，所有美術素材都要交給開發者與主創團隊人工審查。** PR 有美術素材時，CI 的 Art review 檢查會擋下合併，直到團隊成員在 PR 最新的提交上按下核准（Approve）。核准之後又推了新的提交，就要重新核准。
- 請在 PR 附上素材在遊戲裡的截圖。會亮的設施，亮與暗各附一張。
- **審查通過**：程式與素材一起合併。
- **審查沒過**：程式審查通過的話，只合併程式。素材由開發者從 PR 拿掉，之後交給主創團隊處理，或由你在 14 天內另開 PR 補上修正。為了讓開發者能把素材拿掉，請保持 PR 的「Allow edits by maintainers」勾選。

## 測試

```powershell
.\build.ps1 runClientGameTest
```

客戶端遊戲測試會開啟一個真正的遊戲視窗，跑完武器揮擊、金鐘歇息與重生、死亡與殘香、格子背包與品級，並把截圖存到 `build/run/clientGameTest/screenshots`。所有檢查都要通過；改到畫面時，請打開截圖親眼確認。

新功能請在測試裡加上可觀察的檢查（例如物品放進了哪一格、死亡後保留了什麼），而不是只截圖。

CI 在每個 PR 上會實際把遊戲開起來兩次（`.github/workflows/boot.yml`），兩項都要通過：

- **Server boot**：開一台裝了模組的專用伺服器（沒有任何客戶端），跑 `MistinnServerBootTest`。共用程式碼碰到只有客戶端才有的類別時，就是在這裡失敗。本機跑法：`.\build.ps1 runGameTest`。
- **Client boot**：在沒有螢幕也沒有顯示卡的機器上開遊戲（SDL 把視窗開在螢幕外，Mesa 用軟體繪圖），跑短短的 `MistinnSmokeTest`：開得起來、建得出世界、看得到生出的怪物。本機跑法：`.\build.ps1 runClientGameTest -PonlyTest=MistinnSmokeTest`。

失敗時，日誌、崩潰報告與截圖會附在那次執行的 Artifacts 裡。

好友連機平常用直連測：房間測試會從本機以訪客身分登入，檢查邀請碼與房間鑰匙。要連同真正的中繼站一起測（需要網路），加上 `-PliveRelay`，測試會裝上 e4mc，讓訪客從外面經過中繼站登入：

```powershell
.\build.ps1 runClientGameTest -PonlyTest=MistinnRoomTest -PliveRelay
```

README 與官網的照片用拍攝模式在遊戲裡擺好再拍：

```powershell
.\build.ps1 runClientGameTest -PphotoMode
```

只想重拍其中幾個場景時，加上 `-PphotoSet=`，例如 `-PphotoSet=death,executions`（可選：`title`、`places`、`hunter`、`structures`、`lighthouse`、`death`、`executions`、`story`、`inventory`）。

拍攝模式會加入 Sodium 與 Iris，以最高畫質把每個場景拍成 1920×1080，存到 `build/run/clientGameTest/photos`。光影包不隨倉庫提供，請自行把子午線（Meridian）或 Complementary Reimagined r5.9.3 放進 `build/run/clientGameTest/shaderpacks`，並在同一個執行資料夾的 `config/iris.properties` 啟用。

## 格式與品質檢查

提交前執行與 CI 一致的檢查：

```powershell
.\build.ps1 build
```

CI 在 Linux 上以 JDK 25 執行 `./gradlew build`，另外再實際開一次伺服器和遊戲（見上一節）。完整的客戶端遊戲測試很長，仍在本機執行。

每個 PR 另外還有三項必過的檢查：

- **Art review**：開發者與主創團隊以外的貢獻者送來美術素材時，要有團隊成員核准 PR 最新的提交才會通過。改動的檔案多到無法完整列出時，一律交給人工審查。
- **AI disclosure**：開發者與主創團隊以外的貢獻者，PR 說明的「AI 輔助」要勾選其中一項。
- **Co-authors**：提交訊息裡列出的每一位共同作者都要是真人的 GitHub 帳號。

`build` 會一併執行程式碼與註釋風格檢查（Checkstyle，規則在 `config/checkstyle/checkstyle.xml`），任何一條不符就失敗：

- 以 Tab 縮排，每個區塊都有大括號，一行一個敘述，一行不超過 200 欄。
- 方法與建構子的參數一律 `final`；不留未使用的 import 與區域變數。
- 每個型別都有 Javadoc，第一句以句號或冒號結尾；行註解的 `//` 後面空一格，結尾不加句號；註解裡不留 TODO。
- 註解用英式英文（colour、behaviour、centre、grey），不用第一人稱（we、our、us）。

只跑風格檢查：

```powershell
.\build.ps1 checkstyleMain checkstyleClient checkstyleGametest
```

### 名稱與檔案的定型

CI 的第一步是名稱檢查（`config/names/check_names.py`），規則固定如下，不符就失敗：

- **檔案一致**：資源路徑只用小寫英文、數字、`_`、`-`、`.`；每個語系檔的 key 一模一樣；每個物品都有物品模型，模型用到的貼圖都存在；每個物品、方塊、生物在每種語言都有名字；`sounds.json` 寫到的音效檔都存在，每個音效檔都有被 `sounds.json` 用到、也都登記在 `CREDITS.md`。
- **鎖定清單**（`config/names/locked.json`）：存檔與玩家依賴的 id，以及玩家認得的名字，一律不能改。包括物品、方塊、生物、音效事件、附加資料（attachment）、網路訊息、元件、選單、方塊實體與資料檔（配方、戰利品、進度、世界生成）的 id、模組的類別名稱，以及每種語言裡物品、方塊、生物、地點、章節、模式、技能、成就的名稱。鎖定的 id 不能消失或改名，鎖定的名稱文字不能變；新增的也要加進清單。

新增東西，或確定要改一個鎖定的名字時，執行下面的指令，再把 `locked.json` 跟著變更一起提交。PR 的差異會清楚列出改了或刪了什麼，審查時一眼就看得到：

```powershell
python config/names/check_names.py --update
```

只跑名稱檢查：

```powershell
python config/names/check_names.py
```

### 檔案長度

名稱檢查之後是長度檢查（`config/sizes/check_sizes.py`）：`src/` 底下的 Java 檔最多 600 行。這條規則出現前就超過的檔案列在 `config/sizes/oversized.json`，記著當時的行數，只能變短。把其中一個檔案拆到 600 行以內，或縮短了一些，就執行下面的指令讓清單跟著變短；它不會把任何檔案加進清單，也不會調高任何行數。

```powershell
python config/sizes/check_sizes.py --update
```

### 深層檢查

再來是深層檢查（`config/depth/check_depth.py`），找的是編譯得過、卻會在玩家手上出事的錯：換了世界還留著的靜態資料、沒說明死亡會怎樣的存檔資料、沒檢查範圍的網路數字、各語言對不起來的參數、沒列進清單的測試與 mixin、霜銀還沒有對應的 Fabric 介面。完整規則與理由在 [CODE_STYLE.md](CODE_STYLE.md) 的「深層規範」。

```powershell
python config/depth/check_depth.py
```

### 關於檢查訊息

CI 的訊息語氣可能有點讓人無法接受。

這是這個專案的風格，不會因為有人不喜歡就拿掉。每一則訊息都會明確指出檔案、行號、錯在哪、該怎麼改；挖苦的對象永遠是那一行程式碼，不是寫它的人。維護者自己收到的也是同一句話。

**如果你受不了這種口氣，請不要貢獻此專案。** 這不是氣話，只是我們不打算為了讓每個人都舒服而把訊息改得模糊。

**如果你真的熱愛這個專案，又覺得某則訊息說錯了、看不懂，或越過了「針對程式碼」那條線，請開 Issue 告訴我們。** 附上那則訊息和你的理由；說得有道理，我們就改。

## 提交與 Pull Request

提交訊息與 PR 標題使用 Conventional Commits 前綴，搭配簡潔的繁體中文描述：

- `feat:` 新功能，例如 `feat: 新增第一位燈守熄燈人`
- `fix:` 錯誤修復，例如 `fix: 重生後回到金鐘旁而不是出生點`
- `docs:` 文件更新
- `style:` 格式調整
- `refactor:` 重構
- `test:` 測試更新
- `chore:` 雜項

PR 說明照模板填寫：問題與變更後的行為、相關 Issue、AI 輔助、美術素材，以及驗證結果（跑過哪些測試、看過哪些截圖）。改變存檔格式時，補充舊存檔的相容與遷移方式。

只提交與變更相關的檔案。`build/`、`run/`、`.gradle/`、測試世界與任何金鑰都不得提交。

## 發布

版本號從地獄反應器那一版起是 1.2.x：自動發布只會把最後一位加一，前兩位只在值得取名的大改版時手動改，`config/release/plan_release.py` 不接受低於 1.2.0 的版本。

`main` 每累積 20 個提交就自動發布一版（`.github/workflows/auto-release.yml`）：自動開一個只改版本號的 PR「chore: 版本 X.Y.Z」，檢查通過後自己合併，接著打上 tag 並發布。手動合併的版本號也會自動打 tag。不想等滿 20 個，可以在 Actions 手動執行 Auto release 並勾選 `now`。

這需要在本倉庫設定 `RELEASE_TOKEN` 這個 secret：一個只限本倉庫、Contents 與 Pull requests 可讀寫的 fine-grained token。GitHub 不會替工作流程內建權杖開的 PR 跑檢查，所以不能用內建的。

推送 `vX.Y.Z` 的 tag 會自動建置該提交，並把模組 JAR 發布成 GitHub Release，附上自上一版以來的變更清單。發布前會在同一個提交上重跑名稱檢查、建置、伺服器與客戶端開機測試，並確認 JAR 內寫的版本與 tag 一致；任何一項沒過就不發布，啟動器也就不會抓到壞掉的版本。

要自己發布時：

1. 把 `gradle.properties` 的 `version` 改成要發布的版本，經 PR 合併進 `main`。
2. 合併前先在本機跑完整的客戶端遊戲測試（發布流程只跑短的開機測試，不跑整套）。
3. 合併後會自動打 tag。沒有設定 `RELEASE_TOKEN` 時，在 `main` 上自己打 tag 並推送，tag 必須與 `version` 相符，否則發布會失敗：

```powershell
git tag v1.2.0
```

```powershell
git push origin v1.2.0
```

發布後，[霧宿啟動器](https://github.com/keeiv/mistinn-launcher)會在一小時內自動出一個內嵌新版模組的版本。在本倉庫設定 `LAUNCHER_DISPATCH_TOKEN` 這個 secret（一個能執行啟動器倉庫工作流程的金鑰）的話，發布當下就會通知它。

## 回報問題

開發上的錯誤與錯字請在 GitHub 開 Issue，附上 Minecraft 與模組版本、重現步驟，以及 `logs/latest.log`。一般玩家也可以到[森之宿茶室官網](https://moriteahouse.shizune.life/account)回報（作品選「霧宿：追放」）。

## 授權

目前版本使用 **AGPL-3.0-only**，作者為 **Keeiv**；完整條文見 [LICENSE](LICENSE)，著作權聲明見 [NOTICE](NOTICE)。新貢獻採用相同授權，並保留貢獻者的著作權聲明。

專案原創的貼圖、模型與合成音效採相同授權。使用的公眾領域錄音與配樂來源見 [CREDITS.md](CREDITS.md)。
