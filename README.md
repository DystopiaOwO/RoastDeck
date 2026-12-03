# RoastDeck

**RoastDeck** 是一款獨立的 Android 開源咖啡烘焙監控 App（Apache License 2.0），支援 **OLOMO 藍牙烘豆機**（Bluetooth Classic SPP + Modbus RTU）即時溫度取樣、烘焙曲線／RoR 記錄、事件標記，以及相容 [Artisan](https://github.com/artisan-roaster-scope/artisan) 的 **`.alog` 檔案匯出**。

專案目標不是綁定單一烘豆機或公板，而是建立可擴充的裝置架構，讓不同設備透過各自的 Device Profile / Driver 接入。目前第一個內建支援的裝置為 **OLOMO 藍牙烘豆機**，同時也是首次啟動時尚未載入其他設定檔的內建預設 Profile。

> **獨立專案聲明（Disclaimer）**：RoastDeck 為獨立開發與維護的開源專案，與 [Artisan](https://github.com/artisan-roaster-scope/artisan) 官方專案及其維護者沒有任何隸屬、合作或背書關係（RoastDeck is an independent open-source project and is not affiliated with, endorsed by, or sponsored by the [Artisan](https://github.com/artisan-roaster-scope/artisan) project or its maintainers）。本專案僅提供相容於 Artisan 的 `.alog` 檔案匯出格式。

## 核心功能

- **OLOMO 藍牙烘豆機連線**：透過 Android Bluetooth Classic SPP 與通用 Modbus RTU（FC03）讀取豆溫（BT）與環境溫／爐溫（ET）。
- **即時烘焙工作台**：即時 ET / BT 烘焙曲線、RoR 計算、投豆／脫水結束／一爆／出豆等烘焙事件記錄與本機持久化保存。
- **`.alog` 匯出**：將完成的烘焙紀錄匯出為相容於 [Artisan](https://github.com/artisan-roaster-scope/artisan) 的 `.alog` 檔案，方便在桌面端檢視與分析（格式規格見 [`docs/ALOG_EXPORT.md`](docs/ALOG_EXPORT.md)）。
- **可擴充 Device Profile**：可透過本機 JSON 匯入與切換不同機器設定檔。

> 完整開發路線與實機驗證狀態見 [`docs/ROADMAP.md`](docs/ROADMAP.md)。

## Profile 行為

App 維護一個目前啟用的 `activeProfile`：

```text
第一次啟動
→ 預設載入內建 OLOMO Profile

之後載入新的機器 Profile
→ 新 Profile 立即成為 activeProfile
→ 保存為新的預設

下次啟動
→ 優先還原上次使用的 Profile
→ 若該 Profile 無效或不存在，再 fallback 到 OLOMO
```

目前設備頁依啟用的 Profile 篩選已配對裝置；內建 OLOMO 的名稱前綴為 `OLOMO`，其他 Profile 使用各自的 matcher。首次使用時，先在 Android 藍牙設定中配對，再回 App 選取設備。

## 可重用 Modules

烘焙 domain 與 Android 裝置能力已拆成兩個可版本化的 Gradle modules：

- `:artisan-core` — 純 Kotlin/JVM 的 session、sample、RoR、event 與 persistence API。
- `:artisan-android` — 通用 Device Profile、Bluetooth SPP、Modbus、Android transport adapters，以及可公開的 OLOMO factory profile 與通道語意 store。

RoastDeck App（`:app`，`applicationId` / `namespace` 為 `uk.dystopiaowo.roastdeck`）是這些 modules 的消費者，Compose UI 留在 App 內。為維持既有外部專案（如 composite build 消費者）的相容性，`:artisan-core` 與 `:artisan-android` 目前保留原有模組名稱與 Maven 座標（`uk.dystopiaowo.artisan:*`）。模組 ownership、public API、依賴 pin 與升級規則見 [`docs/MODULES_AND_VERSIONING.md`](docs/MODULES_AND_VERSIONING.md)。

## 目標架構

```text
Android 手機 / 平板（RoastDeck）
    │
    ├─ Mobile UI
    ├─ Roast Session / Presentation
    ├─ Profile Registry / Active Profile Store
    ├─ Roaster Device Driver
    ├─ Protocol Client
    └─ Transport
```

第一條實作路徑：

```text
內建 OLOMO Profile
    ↓
OLOMO Device Driver
    ↓
Modbus RTU Client
    ↓
Bluetooth RFCOMM Transport
```

設備層向上提供標準化 sample stream：

```text
Device Driver
    ↓
Standardized Sample Stream
    ↓
Roast Session Core
    ├─ Live Chart
    ├─ RoR Engine
    ├─ Roast Events
    ├─ Persistence / History
    └─ .alog Export
```

未來可以加入其他 Bluetooth、BLE、USB Serial、TCP / WebSocket 或不同協議設備，而不需要重寫 Roast Session、圖表、RoR 或歷史資料核心。

詳細分層見 [`docs/DEVICE_ARCHITECTURE.md`](docs/DEVICE_ARCHITECTURE.md)。

## 第一個支援裝置：OLOMO

目前已知 OLOMO 條件：

| 項目 | 設定 |
| --- | --- |
| Role | 內建 factory default Profile |
| Device matcher | 名稱 prefix `OLOMO`（涵蓋 `OLOMO_` 和 `OLOMO-`） |
| Wireless | Bluetooth，配對後使用 SPP |
| Pairing PIN | `1234` |
| Transport | Bluetooth Classic / SPP |
| Serial | `9600 / 8N1` |
| Timeout | `0.4 s` |
| Protocol | Modbus RTU |
| Channel 1 | Slave `1`, FC03, Register `4096 (0x1000)`, Quantity `1` |
| Channel 2 | Slave `2`, FC03, Register `4096 (0x1000)`, Quantity `1` |
| Default scale | `0.1` |
| Initial polling | `3000 ms` |

沒有自訂通道設定時，內建語意為 Channel 1 / Slave 1 對應豆溫（BT），Channel 2 / Slave 2 對應環境溫／爐溫（ET）。使用者可在設備頁對調通道，已保存的對應不會被預設覆蓋。

完整 OLOMO 資料見 [`docs/devices/OLOMO.md`](docs/devices/OLOMO.md)。

## 建置與測試

需要 JDK 17 與 Android SDK（`compileSdk 36`、`minSdk 26`）：

```bash
./gradlew :artisan-core:test :artisan-android:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug
```

## 技術方向

- Kotlin / 原生 Android（`minSdk 26`）
- Jetpack Compose
- Transport / Protocol / Device Driver / Roast Session / UI 分層
- 優先本機、離線可用
- 不加入不必要的 `INTERNET` 權限、追蹤或雲端相依

## 文件

- [`docs/ROADMAP.md`](docs/ROADMAP.md) — Roadmap 與里程碑規劃
- [`docs/APP_ARCHITECTURE.md`](docs/APP_ARCHITECTURE.md) — App 架構設計
- [`docs/DEVICE_ARCHITECTURE.md`](docs/DEVICE_ARCHITECTURE.md) — 通用裝置分層、Profile 啟用與擴充原則
- [`docs/ALOG_EXPORT.md`](docs/ALOG_EXPORT.md) — Artisan `.alog` 匯出格式相容說明
- [`docs/ROAST_SESSION.md`](docs/ROAST_SESSION.md) — Roast Session Core 與標準化 sample 契約
- [`docs/ROAST_CHART.md`](docs/ROAST_CHART.md) — 即時烘焙曲線與 semantic mapping
- [`docs/ROAST_ROR.md`](docs/ROAST_ROR.md) — RoR 計算與 smoothing 契約
- [`docs/ROAST_EVENTS.md`](docs/ROAST_EVENTS.md) — Roast Event model 與操作規則
- [`docs/ROAST_PERSISTENCE.md`](docs/ROAST_PERSISTENCE.md) — 本機 Session 持久化與 schema migration
- [`docs/devices/OLOMO.md`](docs/devices/OLOMO.md) — OLOMO Device Profile 規格
- [`docs/MODULES_AND_VERSIONING.md`](docs/MODULES_AND_VERSIONING.md) — reusable modules、public API、固定版本與升級規則
- [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md) — 開發流程與 PR 規範

## 授權（License）

本專案採 **Apache License 2.0** 授權，詳見 [`LICENSE`](LICENSE)。

UI 字型（Poppins、Noto Sans TC 思源黑體）透過 Android Google Fonts Downloadable Fonts 載入並採 **SIL Open Font License 1.1** 授權，完整版權與第三方聲明見 [`NOTICE`](NOTICE)。
