# Artisan Mobile

Android 行動版咖啡烘焙監控 App，第一階段目標是讓手機直接連接 OLOMO Artisan 公板，不依賴 Windows、Artisan Desktop、Raspberry Pi 或 ESP32。

> 專案目前處於 **v0.1 PoC**。先驗證 Bluetooth Classic / SPP + Modbus RTU 的實機通訊，再逐步加入完整烘焙功能。

## 目標架構

```text
OLOMO 公板
    │
    │ Bluetooth Classic / SPP
    ▼
Android 手機 / 平板
    │
    ├─ RFCOMM Transport
    ├─ Modbus RTU Client
    ├─ OLOMO Repository
    ├─ Roast Engine
    └─ Mobile UI
```

## v0.1 範圍

v0.1 只處理最小可驗收通訊鏈：

```text
Android → Bluetooth Classic SPP → Modbus RTU → OLOMO → 兩路溫度
```

預計完成：

- 列出並選擇已配對的 `OLOMO_*` Bluetooth 裝置
- RFCOMM / SPP 連線、斷線與重連
- Modbus RTU Function Code 03
- Modbus CRC16 與完整 response validation
- Slave 1 / Slave 2 輪詢
- 原始 register value 與攝氏溫度顯示
- Debug TX / RX HEX、response time、CRC 與錯誤資訊
- 可產生 Android debug APK

v0.1 **不做**：

- 完整烘焙曲線
- RoR 曲線
- Charge / Turning Point / Dry End / First Crack / Drop
- Development Ratio
- 背景曲線
- Artisan profile import/export
- 資料庫與雲端同步
- 火力、風門、轉速或 PID 控制
- Wi-Fi / BLE bridge

## 已知 OLOMO 通訊參數

| 項目 | 設定 |
| --- | --- |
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

目前 **不要假定 Slave 1 / Slave 2 哪一個一定是 BT 或 ET**。第一次實機測試時以加熱單一探針確認 mapping，再固定預設值。

完整資料見 [`docs/OLOMO_PROTOCOL.md`](docs/OLOMO_PROTOCOL.md)。

## 專案管理

本專案採 **GitHub + Linear**：

- GitHub：程式碼、branch、commit、PR、CI、review
- Linear：需求拆解、驗收條件、依賴與進度
- Linear Team：`Artisan Mobile`
- Issue prefix：`ART-`

v0.1 milestone：**OLOMO Bluetooth/Modbus PoC**

目前任務：

1. `ART-1` — Android 專案骨架與 Bluetooth 權限流程
2. `ART-2` — Bluetooth Classic SPP 連線與重連
3. `ART-3` — Modbus RTU FC03 與 CRC16
4. `ART-4` — OLOMO 雙通道輪詢與溫度縮放
5. `ART-5` — PoC 主畫面與 Debug 面板

開發流程與 branch / PR 規則見 [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md)。

## 技術方向

- Kotlin
- 原生 Android
- `minSdk 26`
- UI 預計使用 Jetpack Compose
- 通訊層與 UI 分離
- Bluetooth transport 與 Modbus parser 分離
- 不為 v0.1 加入 Firebase、Analytics、雲端或不必要的 `INTERNET` permission

## 文件

- [`docs/OLOMO_PROTOCOL.md`](docs/OLOMO_PROTOCOL.md) — 已知設備通訊規格與待確認項目
- [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md) — GitHub + Linear 開發流程
- [`AGENTS.md`](AGENTS.md) — Codex / coding agent 執行規則

## 狀態

ART-1 已完成 Android 專案骨架、Bluetooth 權限流程、已配對 `OLOMO_*` 裝置清單，以及 UI 與 Bluetooth transport 的分層。
