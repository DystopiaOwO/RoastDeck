# Coffee × Artisan 共用程式盤點（RIB-228）

這份文件只記錄現況與建議擁有者。它不搬程式、不改行為、不改 pin、不改 OLOMO 的 SPP／UUID／register。

每一項只歸一類：

| 分類 | 意義 |
| --- | --- |
| 已共用 | Coffee 已經呼叫 Artisan 的那份實作，而且該項不在下面的暫緩清單 |
| 應遷入 Artisan | 純計算或格式應以 Artisan 可重用模組為準；Coffee 仍自算，或程式還在 Artisan `app` |
| 應留 Coffee | 產品畫面、建議文案、登入、準備流程、網站與 Apps Script |
| 暫緩 | 藍牙、Driver、Modbus、Session、Drop 寫入、OLOMO 常數，以及開著的 PR #22／#24 |

暫緩優先於「Coffee 已經有呼叫」。Session 與藍牙即使 Coffee 已在用 Artisan 型別，這一輪仍只記暫緩，不再記成已共用。

## 來源

- Artisan：本 repo `main` `5e8f24e9813e3e942b94e24e6d2f2822b485fc08`。
- Coffee：摘錄所記 `main` `edae4d1288a49fd8175b3ea2f756b683e31cf604`。submodule 目錄是空的，沒有讀 pin 住的 Artisan tree。摘錄沒寫到的 Coffee 行為，這裡不補。

## 已共用

這一輪沒有項目放進已共用。

`:artisan-core` 裡已有 RoR 引擎，但 Coffee 沒有 import 名稱含 RoR 的 Artisan 型別。曲線降採樣與 `.alog` 在 Coffee 的原始碼搜尋裡沒有出現。Coffee 已經呼叫的 Session、藍牙、Modbus 與 OLOMO profile 型別改列在暫緩。

## 安全第一批

只標純計算。這三項是下一步可遷的候選，不是這一張 PR 要搬的程式。

| 候選 | 分類 | 為什麼是純計算 |
| --- | --- | --- |
| RoR 引擎 | 應遷入 Artisan | Artisan 引擎只對 snapshot 算 °C/min。Coffee 的即時／歷史算式只做溫度差，不開藍牙、不寫 Session |
| 曲線降採樣 | 應遷入 Artisan | `downsample` 只縮繪圖點。Coffee 沒有對應函式，所以候選是把 Artisan `app` 裡這段演算法放進可重用模組 |
| `.alog` 標準欄位 | 應遷入 Artisan | 桌面 Artisan 欄位（`timex`／`temp1`／`temp2`／`timeindex` 等）是格式對應 |

`ArtisanAlogExporter.export()` 整份不是安全第一批。同一個函式在標準欄位之外還寫入 `artisan_mobile`，其中每個 sample 的 `debug` 含 `tx_hex`、`rx_hex`、`response_time_ms`、`crc_valid`、`error`。標準欄位與這段 debug extension 拆開記，extension 歸暫緩。

## 應遷入 Artisan

| 項目 | Artisan 現況 | Coffee 現況 | 建議擁有者 | 風險 |
| --- | --- | --- | --- | --- |
| RoR 引擎（安全第一批） | `artisan-core` 的 `RoastRateOfRiseCalculator`。trailing window 線性回歸，預設 `windowSize = 5`、`spanMillis = 30_000`，單位 `°C/min`。資料不足是 warm-up，不填假值。見 `docs/ROAST_ROR.md` | 沒有呼叫上述型別。`RoastWorkspaceScreen.rateOfRise` 用相鄰兩筆有 BT 的樣本：`(currentBt - previousBt) * 60_000 / elapsed`，顯示 `°/min`。`HistoryScreen` 在歷史節點之間用溫度差 × 60／秒差估算 | `artisan-core` 的現有引擎。畫面留在 Coffee | 兩邊公式不同。遷的時候不能把 Coffee 的兩點差直接當成已經等於 Artisan 的回歸窗口 |
| 曲線降採樣（安全第一批） | `app` 的 `RoastChartModelFactory`，`DEFAULT_MAX_POINTS = 600`。`downsample` 是 private，保留端點與缺值斷線。原始 sample 仍在 Session。見 `docs/ROAST_CHART.md` | 原始碼沒有 `downsample`、`decimate`、`resample`。即時曲線每個 ET／BT 點都畫 | 演算法可進 `artisan-core`。繪圖元件留在各自的 UI | Coffee 沒有同名函式可刪。`pollingIntervalMs = 3_000` 是取樣間隔，不是降採樣 |
| `.alog` 標準欄位（安全第一批） | `app` 的 `ArtisanAlogExporter` 在寫入 `artisan_mobile` 之前組標準欄位：`version` `3.2.1`、`timex`、`temp1`（ET）、`temp2`（BT）、`timeindex`（CHARGE、DRYe、FCs、FCe、SCs、SCe、DROP、COOL）、以及同一組 map 裡的其餘桌面欄位。缺值溫度寫成 `-1.0`。驗證 commit `58be9351f258240575b50948a18ffde0d8b2cab7`。見 `docs/ALOG_EXPORT.md` | 在列出的程式與文件副檔名裡搜 `alog`，命中的都是 `catalog` 或 `dialog` 的子字串。沒有 `.alog` 讀寫 | 標準欄位格式可進 `artisan-core`。Android 存檔與分享留在 Artisan `app` | `timeindex` 會讀取已經存在的 DROP 事件來填索引，這不是 Drop 寫入。現行程式還要求 STOPPED、唯一 ET、唯一 BT、攝氏。整份 `export()` 同時掛上 debug extension，所以不能把這個 class 整份標成安全第一批 |

Coffee 網站 `site-src` 的 milestone `ror`、`Index.html` 的 RoR 表、以及 Apps Script 的 `shiftRorRange` 不在這一批，見應留 Coffee。

## 應留 Coffee

| 項目 | 現況 | 建議擁有者 | 理由 |
| --- | --- | --- | --- |
| AI／文案用的 RoR | `RoastAdviceSegment.ror` 是字串。準備畫面顯示「各階段 RoR」，資料來自 AI 建議。`api-script/Api.js` 與 `Code.js` 有 `shiftRorRange`。`Index.html` 的 `.ror-table` 預設「等待 AI 回應。」該檔的 `buildCurvePoints` 只推 `{x, y, label}` | Coffee | 這是建議區間與文案，不是溫度時間序列引擎 |
| 網站 milestone 曲線上的 `ror` | `site-src/app/page.tsx` 的 `formatRoR`、`buildCurvePoints` 在相鄰 milestone 上算 `ror`。`site-src`、`Index.html`、`Code.js`、`api-script` 沒有 Artisan module import | Coffee | 網站呈現。沒有 Artisan import，不納入 Android 模組的安全第一批 |
| 里程碑取點曲線 | 歷史 `curvePoints`、網站與 `Index.html` 的 `buildCurvePoints` 只取入豆、回溫、脫水（固定 150）、一爆、二爆、出豆，並丟掉時間不遞增的點 | Coffee | 摘錄裡這是里程碑點，不是對密採樣做降採樣 |
| 工作台與準備流程自己的狀態 | `RoastWorkspaceState`、`RoastWorkspaceSummary`、elapsed ticker、`PreparedRoastSession`、`RoastPreparationRepository`（`FAKE`／`LIVE`，SharedPreferences `roast_preparation`）、`ReplayRoastSource` | Coffee | `ARCHITECTURE.md` 寫 `core:model` 不重建 Artisan 的 `RoastSession`／`RoastSample`／`RoastEvent`。Replay 不連藍牙 |
| 登入 session | `MobileSession` | Coffee | 摘錄寫明這是登入，不是烘豆 `RoastSession` |
| 操作與權限畫面 | `OperationsScreen`、`CoffeeRoastAiApp`、`RoastWorkflowRoutes` 的設定與權限 UI | Coffee | 畫面編排。底層藍牙呼叫另列暫緩 |
| 出豆溫度建議區間 | `RoastAdvice.dropTemp`、`RoastTiming` 的 drop 時間、網站的 `dropTemp`／`dropTime`、`getDropTempRange`、`updateDevelopmentTime` | Coffee | 建議數字與發展時間。不是裝置 Drop 寫入 |
| `ChargeDropDetector` | controller 的 private class。BT 從高點下跌超過 `chargeDropThresholdC`（預設 5.0）、連續 `chargeDropConfirmationSamples`（預設 2）筆時自動記 `CHARGE`。預設 `autoDetectCharge = false` | Coffee | 它記的是 CHARGE，不是 Drop。Artisan `main` 沒有同名偵測器 |

## 暫緩

等 GitHub PR #22、#24 與真機驗收之後再談遷移。這一張 PR 不改下列路徑。

PR #22（open，`codex/art-8` → `main`）碰到：

- `app/src/main/java/uk/dystopiaowo/artisanmobile/profile/BuiltInDeviceProfiles.kt`
- `app/src/test/kotlin/uk/dystopiaowo/artisanmobile/profile/BuiltInDeviceProfilesTest.kt`

PR #24（open，`codex/art-50` → `codex/art-8`，疊在 #22 上）碰到：

- `README.md`
- `app/src/main/java/uk/dystopiaowo/artisanmobile/ArtisanAppActivity.kt`
- `app/src/main/java/uk/dystopiaowo/artisanmobile/ui/app/ArtisanAppScreens.kt`
- `app/src/main/java/uk/dystopiaowo/artisanmobile/ui/app/ArtisanHomeScreen.kt`
- `app/src/main/java/uk/dystopiaowo/artisanmobile/ui/app/RoastCompleteScreen.kt`
- `app/src/main/java/uk/dystopiaowo/artisanmobile/ui/components/ArtisanComponents.kt`
- `app/src/main/java/uk/dystopiaowo/artisanmobile/ui/components/ArtisanPage.kt`
- `app/src/main/java/uk/dystopiaowo/artisanmobile/ui/monitor/DeviceMonitorScreen.kt`
- `app/src/main/java/uk/dystopiaowo/artisanmobile/ui/profile/ProfileScreen.kt`
- `app/src/main/res/values/home_strings.xml`
- `app/src/main/res/values/page_strings.xml`
- `artisan-android/src/main/java/uk/dystopiaowo/artisanmobile/transport/AndroidBluetoothDeviceRepository.kt`
- `artisan-core/src/main/kotlin/uk/dystopiaowo/artisanmobile/roast/ChargeTemperatureDropDetector.kt`
- `artisan-core/src/test/kotlin/uk/dystopiaowo/artisanmobile/roast/ChargeTemperatureDropDetectorTest.kt`

| 項目 | Artisan `main` | Coffee 摘錄 | 暫緩理由 |
| --- | --- | --- | --- |
| 藍牙 | `:artisan-android` 的 SPP transport、權限、已配對裝置、`BluetoothSppModbusExchange`。內建 profile 的 UUID 見下方 OLOMO 列 | 呼叫上述型別。`OLOMOProductionRoastSource` 另有 connect／reconnect／`awaitConnected`／`ensureBluetoothReady`、已配對裝置選擇，以及 Android `BluetoothManager`。裝置名在 SharedPreferences `olomo_roast_source`。`RoastSource` 註解寫 without a Bluetooth device | #22 改裝置名稱比對，#24 改 `AndroidBluetoothDeviceRepository`。SPP 尚未實機凍結 |
| Driver | `app` 的 `ModbusDeviceRepository`／`ModbusPollingSession` | 原始碼與文件沒有獨立的 `Driver` 型別、檔名或 driver 用字。輪詢在 `OLOMOProductionRoastSource.pollContinuously` | 裝置編排還在藍牙／OLOMO 路徑上。Coffee 沒有可對照的 Driver 檔，這裡不另編一個 |
| Modbus | `:artisan-android` 的 `ModbusRtuClient`（FC03、CRC16、frame 檢查） | 呼叫 `readHoldingRegister`、`close`、`debugSnapshot`。沒有自己的 frame／CRC；CRC 只出現在 `debugSnapshot().crcValid` 的 log。輪詢時乘 `channel.scale`，並把 `channel-1` 映成 ET、`channel-2` 映成 BT | 與藍牙連線和 OLOMO register 綁在同一條讀取路徑。register 仍是未驗證 |
| Session | `:artisan-core` 的 `RoastSession`、sample、event store、repository 與 serializer。見 `docs/ROAST_SESSION.md` | `RoastWorkspaceController` 呼叫 `start`／`accept`／`stop` 與 `RoastEventStore`。`saveCompletedSession` 只在 controller 與 `RoastWorkspaceControllerTest` 出現；測試裡有 `InMemoryRoastRepository`。App 完成態走 `completedStateStore`，摘錄沒有看到生產程式呼叫 `RoastSessionRepository.save` | 契約已經被 Coffee 呼叫，但 #24 改到工作階段路徑。這一輪不把 Session 再遷一次，也不把它算進安全第一批 |
| Drop 寫入 | `main` 沒有 Drop 寫入偵測器。`ChargeTemperatureDropDetector` 只在 PR #24 的新增檔 | `RoastWorkspaceMilestone.DROP` 映到 `RoastEventTypes.DROP`。`recordDropWithoutFinishing` 呼叫 `addEvent`。`finishOnDrop` 預設 true；live session 在 `RoastWorkflowRoutes` 設成 `finishOnDrop = !liveSession`、`recordDropWhenStopped = liveSession` | 寫入路徑跨 Artisan event store 與 Coffee 結束流程，且 Artisan 側改動在未合併的 #24。不要把 #24 的偵測器寫成 `main` 已有 |
| `.alog` 的 `artisan_mobile` extension | `export()` 把 extension 掛在標準欄位後面。頂層有 session id、起迄時間、profile id／version、`profile_json`、裝置名稱與位址、channels、samples、events。每個 sample 的 `debug` 有 `tx_hex`、`rx_hex`、`response_time_ms`、`crc_valid`、`error` | 沒有 `.alog` 程式 | debug 夾帶連線 TX／RX 與 CRC。其餘鍵是 Session／profile／裝置快照。整段 extension 暫緩，不進安全第一批 |
| OLOMO 常數 | `BuiltInDeviceProfiles`：UUID `00001101-0000-1000-8000-00805F9B34FB`、`namePrefix = OLOMO_`、Slave 1 與 Slave 2、register `0x1000`、quantity 1、scale `0.1`、timeout `400` ms、polling `3000` ms、`BLUETOOTH_CLASSIC_SPP`。這支檔在 #22 的 diff 裡 | `OLOMO_PROFILE` 寫入同一個 UUID、`BLUETOOTH_CLASSIC_SPP`、slave `1`／`2`、register `0x1000`、scale `0.1`、unit `°C`、`responseTimeoutMs = 400`、`pollingIntervalMs = 3_000` | SPP、UUID、register 維持未驗證。#22 正在改內建 profile 的發現條件。這裡只並列兩邊原始碼現況，不改規格 |

`ChannelSemanticStore` 對內建 `olomo` 的 `channel-1`／`channel-2` 回傳 ET／BT。這和 Coffee 的 `channel-1` → ET、`channel-2` → BT 方向相同。文件仍有衝突，見下一節，所以這組對應不在這裡改成已驗證。

## Pin

Coffee `main` HEAD 是 `edae4d1288a49fd8175b3ea2f756b683e31cf604`。這一顆上面有兩個不同的 SHA。這組不一致就是 Coffee #60 要修的。artisan 這張 PR 不改 pin，也不改 Coffee。

| 記錄位置 | SHA | Artisan 歷史上的 commit 主旨 |
| --- | --- | --- |
| gitlink `android-app/external/artisan-mobile`（`.gitmodules` 的 path；`git ls-tree` mode `160000`） | `1693ce5a89c3c4a4b57ecea50dce591089b4f431` | `build: align reusable modules with CoffeeRoastAI toolchain (ART-30)` |
| `android-app/ARTISAN_MODULES.md` 與 Android CI `.github/workflows/android-ci.yml` 的 checkout `ref` | `b342245f30b878a232ea64fa69b5c5ad2a5fd69f` | `ART-29: Extract reusable Artisan modules` |

摘錄寫明：文件把 gitlink 稱為權威 pin，但 CI workflow 的 `ref` 是文件裡的 SHA，不是 gitlink。`git submodule status` 同一 gitlink，前綴 `-`，工作目錄沒有檔案。因此沒有用 pin 住的 tree 核對 class 屬於哪一個 artifact。對齊這兩個 SHA 留給 Coffee #60。

座標兩邊都寫 `0.1.0`：`:core:roast` 以 `api` 依賴 `uk.dystopiaowo.artisan:artisan-core:0.1.0`；`:app` 以 `implementation` 依賴 `uk.dystopiaowo.artisan:artisan-android:0.1.0`。import 套件名是 `uk.dystopiaowo.artisanmobile.*`。

在 Artisan `main` 的原始碼裡，`uk.dystopiaowo.artisanmobile.roast` 位於 `:artisan-core`；摘錄列出的 `domain`／`profile`／`protocol`／`transport` 型別位於 `:artisan-android`。這是 `5e8f24e` 的位置，不是 gitlink 或文件 pin 的 tree。

## 文件衝突

只標出衝突，不在這張 PR 裡選邊或改規格。

1. BT／ET。`docs/devices/OLOMO.md`、`docs/ROAST_CHART.md`、`docs/APP_ARCHITECTURE.md` 寫 Channel 1／Slave 1 = ET、Channel 2／Slave 2 = BT。`docs/OLOMO_PROTOCOL.md` 第 7 節、`README.md`、`AGENTS.md` 寫 Slave 1／2 對 BT／ET 尚未確認。程式預設（Artisan `ChannelSemanticStore` 與 Coffee `pollContinuously`）跟前者。實機狀態仍記為未驗證。
2. scale `0.1`。`README.md` 的表寫「實機驗證」。`docs/devices/OLOMO.md`、`docs/OLOMO_PROTOCOL.md`、`AGENTS.md` 仍把它放在 Protocol Freeze 前待確認。Artisan `BuiltInDeviceProfiles` 與 Coffee `OLOMO_PROFILE` 都寫 `0.1`。
3. SPP UUID。`docs/devices/OLOMO.md` 與 `docs/OLOMO_PROTOCOL.md` 都寫 v0.1 先試標準 UUID `00001101-0000-1000-8000-00805F9B34FB`，失敗不要猜別的 UUID。Artisan 與 Coffee 的 profile 都寫了這個值。文件狀態是待 Android 實機確認。
4. 消費範圍。`docs/MODULES_AND_VERSIONING.md` 寫 Coffee 消費 `artisan-core`，並且不 import Artisan UI 或 OLOMO implementation。Coffee `ARTISAN_MODULES.md` 也把範圍寫成 `artisan-core` 與 `core:roast`。tree 裡 `:app` 另外直接依賴 `artisan-android`，並在 `OLOMO_PROFILE` 自填 OLOMO 常數。摘錄沒有列出對 Artisan `BuiltInDeviceProfiles` 的 import。
5. Pin。gitlink `1693ce5a89c3c4a4b57ecea50dce591089b4f431`（`android-app/external/artisan-mobile`）與 `android-app/ARTISAN_MODULES.md`、Android CI 所寫的 `b342245f30b878a232ea64fa69b5c5ad2a5fd69f` 不是同一個值。這是 Coffee #60 要修的。`MODULES_AND_VERSIONING.md` 要求 gitlink 與座標一起升級；這張 PR 不動 pin。
6. 文件落後於 `main`，與此盤點的分類無關，也不在這裡改：`README.md`「目前狀態」仍寫 ART-1～ART-6；`docs/ROADMAP.md` 把 Artisan 匯出放在 v0.3 方向，而 `docs/ALOG_EXPORT.md` 與 exporter 已在 ART-20。`README.md` 同時在 PR #24 的 diff 裡。

## 尚未實機確認

- Android 標準 SPP UUID 能否建立 RFCOMM。
- Slave 1／2、register `4096 / 0x1000`、FC03，以及 scale `0.1` 是否可以當成已凍結規格。
- 3000 ms polling 的實機穩定度。
- PR #22 的裝置名稱比對，與 PR #24 的 SPP／Drop 行為。

下一張相關 issue 是 RIB-229。這份文件不開始搬程式。
