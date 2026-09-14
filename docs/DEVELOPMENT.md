# Development Workflow

本專案以 **Linear 管需求、GitHub 管程式碼**。

目標是讓每個工作都可以獨立驗收、獨立 review，避免把大量需求塞進單一 branch / PR。

## 1. Linear

Linear Team：

```text
Artisan Mobile
```

Issue prefix：

```text
ART-
```

每個 Issue 必須有：

- 明確目標
- 可驗收條件
- 已知限制
- 必要依賴
- 不在本任務內的範圍

如果功能無法在一個 PR 中清楚驗收，應拆成多個 Issue。

## 2. Branch

一個 Linear Issue 對應一個主要 branch。

命名優先使用 Linear 自動產生格式，例如：

```text
art-1
art-2
art-3
```

若需要描述，可使用：

```text
art-1/android-project-bootstrap
```

但 Issue identifier 必須保留。

不要在同一 branch 混入其他未關聯 Issue。

## 3. Commit

Commit 要描述實際變更，不使用無意義訊息，例如：

```text
fix
update
changes
```

建議：

```text
feat: add active device profile store
feat: add Bluetooth RFCOMM transport
fix: validate Modbus response CRC
refactor: separate device profile from protocol parser
test: add Modbus FC03 response cases
docs: document OLOMO profile assumptions
```

若適合，可在 commit body 或 PR 中關聯 `ART-x`。

## 4. Pull Request

每個功能 Issue 原則上使用一個 PR。

PR 必須包含：

- 對應 Linear Issue
- 本次做了什麼
- 如何測試
- 驗收條件完成狀態
- 尚未驗證的實機項目
- 明確列出不在本 PR 範圍內的項目

不要因為「順手」擴張 scope。

## 5. Review / Merge

建議流程：

```text
Linear Issue
    ↓
Codex 實作
    ↓
GitHub PR
    ↓
GPT / 人工 Code Review
    ↓
Codex 修正
    ↓
Review 通過
    ↓
Merge
    ↓
Linear Issue Done
```

若 review 發現的是新功能需求，而不是本 Issue 缺陷，優先建立新的 Linear Issue，不要把原 PR 無限擴張。

## 6. v0.1 開發順序

```text
ART-1
 ├─ ART-2
 └─ ART-3
      ↓
    ART-4
      ↓
    ART-5
```

### ART-1

Android 專案骨架、Bluetooth 權限、Device Profile 基礎與 active-profile 狀態管理。

最低行為：

- 首次啟動預設 OLOMO Profile
- 保存 `activeProfileId`
- 啟動時還原上次 active Profile
- 若 persisted Profile 不存在 / 無效，fallback OLOMO
- 未來 Profile loader 可在載入新 Profile 時把它設為新的 active/default Profile

v0.1 不要求完整外部 Profile 匯入 UI。

### ART-2

Bluetooth Classic RFCOMM / SPP transport。

Transport 必須保持通用，不知道 OLOMO。

### ART-3

獨立、通用的 Modbus RTU FC03 / CRC16 parser 與 unit tests。

`ART-2` 與 `ART-3` 可在 `ART-1` 完成後平行開發。

### ART-4

整合 active Device Profile + transport + protocol；用 OLOMO Profile 完成雙 slave polling。

### ART-5

建立 PoC 主畫面與 Debug panel，顯示目前 active Profile 與連線資訊。

## 7. Architecture Boundary

v0.1 必須維持以下分層：

```text
UI
 ↓
ViewModel
 ↓
Roast / Device Session
 ↓
Profile Registry / Active Profile Store
 ↓
Roaster Device Driver
 ↓
Protocol Client
 ↓
Transport
```

### Profile Registry / Active Profile Store

負責：

- 內建 OLOMO Profile
- Profile 列表 / Registry
- `activeProfileId`
- active Profile 的保存與還原
- fallback OLOMO

規則：

```text
沒有既存設定 → OLOMO
載入新 Profile → 新 Profile 成為 active + persisted default
手動切換 Profile → 新選擇成為 active + persisted default
下次啟動 → 還原 persisted active Profile
失效 → fallback OLOMO
```

搜尋裝置時由 active Profile 的 discovery 設定決定，不使用 App 全域 OLOMO filter。

### Bluetooth Transport

負責：

- discovery / bonded-device access 所需的底層能力
- socket lifecycle
- connect / disconnect
- raw byte read / write
- transport error

不負責：

- OLOMO 名稱規則
- Modbus register 意義
- BT / ET mapping
- 溫度 scale
- RoR

### Modbus RTU

負責：

- request encoding
- CRC16
- response framing
- protocol validation
- exception response

不負責：

- OLOMO channel mapping
- Android Bluetooth lifecycle
- UI

### Device Driver

負責將 active Profile 內的：

- discovery / matcher
- protocol config
- Slave / register
- polling sequence
- scale
- sample model

與通用 transport / protocol client 組合。

OLOMO 只是第一個 Driver/Profile，不建立全 App 依賴的 `OlomoRepository`。

### Roast Engine

v0.1 尚未正式實作。

未來負責：

- BT / ET semantic mapping
- RoR
- roast events
- roast state
- development metrics

## 8. Testing

可以不接真機測試的部分，必須先自動化測試。

Profile 狀態至少測：

- 無 persisted profile → OLOMO
- 有有效 persisted profile → 使用 persisted profile
- 切換 / 載入新 profile → activeProfileId 更新
- persisted profile 失效 → fallback OLOMO

Modbus 至少測：

- CRC16 known vector
- request frame generation
- valid FC03 response
- unsigned UInt16 parsing
- wrong CRC
- wrong slave
- wrong function
- short frame
- exception response

Bluetooth 真機測試則記錄：

- 手機型號 / Android 版本
- active Profile
- discovered / selected device name
- pair 狀態
- UUID / RFCOMM 結果
- TX / RX HEX
- reconnect 行為

## 9. Scope Control

v0.1 禁止未經 Linear Issue 規劃自行加入：

- 雲端帳號
- Firebase
- Analytics
- 網路服務
- 完整外部 Profile 匯入 UI
- 第二種實機 Device Driver
- Wi-Fi / BLE bridge
- ESP32 / Raspberry Pi
- 烘豆機控制
- PID
- Artisan profile 相容
- 完整 chart / RoR / event system

如果實作過程發現確實需要，先新增或調整 Linear Issue，再進行。
