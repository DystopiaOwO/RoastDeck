# Artisan Mobile

Android 行動版咖啡烘焙監控 App。目標不是綁定單一烘豆機或公板，而是建立可擴充的裝置架構，讓不同設備透過各自的 Device Profile / Driver 接入。

目前第一個實作與驗證的裝置是 **OLOMO Artisan 公板**。OLOMO 同時是 App 在「尚未載入任何其他設定檔」時的內建預設 Profile。

> 專案目前處於 **v0.1 PoC**。先用 OLOMO 驗證完整通訊鏈，但核心層不得寫死 OLOMO。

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

搜尋裝置時，不是永遠搜尋 `OLOMO_*`；而是由目前 `activeProfile` 決定搜尋方式、Transport 與 matcher。

## 目標架構

```text
Android 手機 / 平板
    │
    ├─ Mobile UI
    ├─ Roast / Device Session
    ├─ Profile Registry / Active Profile Store
    ├─ Roaster Device Driver
    ├─ Protocol Client
    └─ Transport
```

第一條實作路徑：

```text
內建 OLOMO Profile
    ↓
Modbus RTU Client
    ↓
Bluetooth RFCOMM Transport
```

未來可以載入其他 Bluetooth、BLE、USB Serial、TCP / WebSocket 或不同協議設備的 Profile，而不需要重寫 UI、Roast Engine 或既有 protocol parser。

詳細分層見 [`docs/DEVICE_ARCHITECTURE.md`](docs/DEVICE_ARCHITECTURE.md)。

## v0.1 範圍

v0.1 只完成第一個可驗收 end-to-end path：

```text
Android → OLOMO Profile → Bluetooth Classic SPP → Modbus RTU → 兩路溫度
```

預計完成：

- Android 專案骨架與 Bluetooth 權限
- Device Profile 基礎資料模型
- 內建 OLOMO Profile 作為 factory default
- 保存 / 還原 `activeProfileId` 的基礎狀態管理
- 搜尋流程由 active Profile 的 discovery 設定決定
- RFCOMM / SPP 連線、斷線與重連
- 通用 Modbus RTU Function Code 03 client
- Modbus CRC16 與完整 response validation
- OLOMO Profile 的雙 Slave / Register polling
- 原始 register value 與攝氏溫度顯示
- Debug TX / RX HEX、response time、CRC 與錯誤資訊
- 可產生 Android debug APK

v0.1 **不做**：

- 完整的外部 Profile 匯入 UI
- 第二種實機裝置 Driver
- 完整烘焙曲線
- RoR 曲線
- Charge / Turning Point / Dry End / First Crack / Drop
- Development Ratio
- 背景曲線
- Artisan profile import/export
- 資料庫與雲端同步
- 火力、風門、轉速或 PID 控制
- Wi-Fi / BLE bridge

## Device Profile 原則

設備專屬資訊只能放在對應 Profile / Driver，例如：

- 裝置搜尋 / matcher
- Transport 類型
- Protocol 類型
- Slave / Register
- Channel scale / unit
- Polling interval
- 裝置能力

通用 Bluetooth transport 不知道 OLOMO；通用 Modbus parser 不知道 BT / ET 或溫度 scale。

## 第一個支援裝置：OLOMO

目前已知 OLOMO 條件：

| 項目 | 設定 |
| --- | --- |
| Role | 內建 factory default Profile |
| Device matcher | 名稱 prefix `OLOMO_` |
| Wireless | Bluetooth，Windows 配對後建立 COM Port |
| Pairing PIN | `1234` |
| Transport | Bluetooth Classic / SPP（待 Android 實機最終確認） |
| Serial | `9600 / 8N1` |
| Timeout | `0.4 s` |
| Protocol | Modbus RTU |
| Channel 1 | Slave `1`, FC03, Register `4096 (0x1000)`, Quantity `1` |
| Channel 2 | Slave `2`, FC03, Register `4096 (0x1000)`, Quantity `1` |
| Default scale | `0.1`（實機驗證） |
| Initial polling | `3000 ms` |

目前 **不要假定 Slave 1 / Slave 2 哪一個一定是 BT 或 ET**。第一次實機測試時以加熱單一探針確認 mapping，再更新 OLOMO Profile 預設值。

完整 OLOMO 資料見 [`docs/devices/OLOMO.md`](docs/devices/OLOMO.md)。

## 專案管理

本專案採 **GitHub + Linear**：

- GitHub：程式碼、branch、commit、PR、CI、review
- Linear：需求拆解、驗收條件、依賴與進度
- Linear Team：`Artisan Mobile`
- Issue prefix：`ART-`

v0.1 milestone：**Device Framework + OLOMO Bluetooth/Modbus PoC**

目前任務：

1. `ART-1` — Android 專案骨架、Bluetooth 權限、Device Profile / activeProfile 基礎
2. `ART-2` — Bluetooth Classic SPP transport
3. `ART-3` — 通用 Modbus RTU FC03 與 CRC16
4. `ART-4` — Device Profile / Driver 串接與 OLOMO 雙通道輪詢
5. `ART-5` — PoC 主畫面與 Debug 面板

開發流程與 branch / PR 規則見 [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md)。

## 技術方向

- Kotlin
- 原生 Android
- `minSdk 26`
- UI 預計使用 Jetpack Compose
- Transport / Protocol / Device Driver / UI 分層
- 不為 v0.1 加入 Firebase、Analytics、雲端或不必要的 `INTERNET` permission

## 文件

- [`docs/DEVICE_ARCHITECTURE.md`](docs/DEVICE_ARCHITECTURE.md) — 通用裝置分層、Profile 啟用與擴充原則
- [`docs/devices/OLOMO.md`](docs/devices/OLOMO.md) — 第一個 OLOMO Device Profile 規格
- [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md) — GitHub + Linear 開發流程
- [`AGENTS.md`](AGENTS.md) — Codex / coding agent 執行規則

## 狀態

ART-1 已完成 Android 專案骨架、Bluetooth 權限流程、Device Profile Registry、`activeProfileId` 持久化，以及由 active Profile 驅動的已配對裝置搜尋。內建 OLOMO Profile 作為 factory default。
