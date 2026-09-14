# AGENTS.md

本文件提供 Codex / coding agent 在本 repository 執行任務時的固定規則。

## 1. 任務來源

開發工作以 Linear `Artisan Mobile` Team 的 `ART-*` Issue 為準。

開始任務前：

1. 讀取指定 Linear Issue 的完整內容與驗收條件
2. 檢查 blocker / dependency
3. 讀取本 repository 的 `README.md`
4. 讀取 `docs/DEVICE_ARCHITECTURE.md`
5. 讀取與該裝置相關的 `docs/devices/*.md`
6. 只處理該 Issue scope

如果 Issue 與文件有衝突，先指出衝突，不要自行擴張需求。

## 2. Git Workflow

- 一個 `ART-*` Issue 對應一個主要 branch / PR
- branch 必須保留 Linear identifier，例如 `art-1`
- 不在 `main` 直接進行功能開發
- PR 必須關聯對應 Linear Issue
- 不把無關 refactor 或新功能混進同一 PR

## 3. v0.1 技術邊界

v0.1 使用 OLOMO 完成第一條實機路徑，但 App 核心不得綁定 OLOMO：

```text
Android
  ↓
activeProfile = OLOMO（首次啟動）
  ↓
Bluetooth RFCOMM Transport
  ↓
Modbus RTU Client
  ↓
OLOMO Device Driver
  ↓
兩路溫度
```

未經新的 Linear Issue 明確要求，不得自行加入：

- Firebase
- Analytics
- 雲端同步
- 帳號系統
- INTERNET permission
- Wi-Fi / BLE bridge
- ESP32 / Raspberry Pi
- PID 或設備控制
- 完整 Artisan 相容層
- 完整 chart / RoR / event system
- 第二種實機 Device Driver
- 完整外部 Profile 匯入 UI

## 4. Device Architecture

必須遵守 `docs/DEVICE_ARCHITECTURE.md`。

核心原則：

- OLOMO 是沒有既存設定時的 factory default Profile
- App 必須維護 `activeProfile`
- 第一次啟動時 `activeProfile = OLOMO`
- 日後載入新的 Device Profile 時，新 Profile 立即成為 `activeProfile`
- `activeProfileId` 必須持久化，下次啟動優先還原上次使用的 Profile
- 若持久化 Profile 不存在或無效，才 fallback 到 OLOMO
- 搜尋裝置由目前 `activeProfile` 的 transport / discovery matcher 決定
- 不得把 `OLOMO_*` 寫成整個 App 的全域 Bluetooth 篩選條件
- Transport 不理解裝置廠牌、register、BT / ET 或 scale
- Protocol client 不理解裝置語意
- 裝置專屬的 Slave / Register / scale / polling 放在 Device Profile / Driver
- 新增其他設備時，原則上不應修改既有 Bluetooth transport 或 Modbus parser

建議分層：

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

不得建立整個 App 都依賴的 `OlomoRepository` 類型架構。

## 5. 不要猜設備協議

OLOMO 已知規格以 `docs/devices/OLOMO.md` 為準。

特別注意：

- Bluetooth Classic / SPP 是目前最合理的 OLOMO transport 判斷，但仍需要 Android 實機確認
- 不要硬編碼非必要 UUID fallback
- 不要假定 OLOMO Slave 1 / Slave 2 已知對應 BT / ET
- OLOMO `0.1` scale 需要實機驗證
- OLOMO polling v0.1 先維持 `3000 ms`

如果實機行為與文件不同：

1. 保存 TX / RX HEX 與 error
2. 描述差異
3. 不用猜測方式把它「修到能跑」
4. 回報需要更新 device profile / protocol assumption 的地方

## 6. Android

- Kotlin
- `minSdk 26`
- target / compile SDK 使用專案當下可用穩定版本
- UI 可使用 Jetpack Compose
- Android 12+ 正確處理 Bluetooth runtime permission
- 不要求未使用的 permission
- 不因 Compose recomposition 或 rotation 建立重複 Bluetooth socket
- blocking I/O 不得跑在 main thread
- `activeProfileId` 的持久化可使用輕量本機設定儲存，例如 DataStore；不要為此加入資料庫或雲端

v0.1 只需完成 active-profile 狀態與 OLOMO factory default；不需要提前製作完整 Profile 檔案匯入介面。

## 7. Modbus

v0.1 不需要大型 Modbus framework。

Modbus client 必須是通用層，至少支援：

- FC03 Read Holding Registers
- CRC16
- slave validation
- function validation
- byte count validation
- short frame handling
- exception response
- timeout/error propagation

CRC 在 production code 必須實際計算，不可 hard-code request CRC。

不要把 OLOMO register 或 scale 寫入通用 Modbus parser。

## 8. Tests

只要能在無真機情況測試，就必須提供 unit test。

尤其 Modbus：

- CRC known vectors
- request encoder
- valid response
- wrong CRC
- wrong slave
- wrong function
- short/incomplete response
- exception response
- UInt16 boundary values

Profile / active-profile 邏輯若為純函式，也應測：

- 無既存設定時 fallback OLOMO
- 有有效 persisted profile 時優先使用 persisted profile
- 載入 / 切換新 Profile 後 activeProfile 更新
- persisted profile 無效時 fallback OLOMO

不要用 mock 掩蓋 protocol parser 的真實 byte behavior。

## 9. Debugability

v0.1 的 Debug 資訊是功能的一部分，不是臨時程式碼。

需要能取得：

- active device profile
- connection state
- device name / MAC
- last TX HEX
- last RX HEX
- response latency
- CRC result
- parsed raw value
- last error

不要在完成 UI 時把這些資訊刪掉。

## 10. 完成任務時

完成 Linear Issue 後，回報至少包含：

1. 實作摘要
2. 修改檔案
3. 測試方式與結果
4. 驗收條件逐項狀態
5. 尚未實機確認事項
6. 若產生 APK，提供 artifact/path
7. PR URL

不要自行開始下一個 Linear Issue。
