# AGENTS.md

本文件定義 coding agent 在 RoastDeck repository 執行任務時的不可化約判斷準則與工作流程；可機械檢查的邊界由 `scripts/check-architecture-boundaries.sh` 與 Gradle 測試/Lint 強制執行。

## 1. 任務與 Git Workflow

- 以 Linear `Artisan Mobile` 的 `ART-*` Issue 為唯一任務來源；不自行開始下一個 Issue。
- 開工前先讀取目標 Issue 完整內容、驗收條件與 blocker；若 Issue 與現有文件衝突，先指出衝突，不自行擴張需求。
- 按需查閱對應文件（勿一次全量載入無關文件）：
  - 架構與模組分層：`docs/APP_ARCHITECTURE.md`、`docs/DEVICE_ARCHITECTURE.md`、`docs/MODULES_AND_VERSIONING.md`
  - 設備與協定：`docs/PROFILE_SCHEMA.md`、`docs/devices/OLOMO.md`、`docs/OLOMO_PROTOCOL.md`
  - 烘焙核心與儲存：`docs/ROAST_SESSION.md`、`docs/ROAST_ROR.md`、`docs/ROAST_EVENTS.md`、`docs/ROAST_CHART.md`、`docs/ROAST_PERSISTENCE.md`、`docs/ROAST_SQLITE.md`、`docs/ALOG_EXPORT.md`
  - UI 與開發規範：`docs/ui/ui-design.md`、`docs/ui/components.md`、`docs/DEVELOPMENT.md`
- 一個 `ART-*` Issue 對應一個主要 branch / PR（branch 名稱須含 issue identifier，例如 `art-78`），不在 `main` 直接開發，不混入無關 refactor。

## 2. 開發與工程準則

- **最小改動與範圍控制（Scope Control）**：僅實作 Issue scope 所需改動。未經對應 Linear Issue 核准，不自行加入寫入控制（火力/風門/轉速/PID）、雲端同步/帳號、Firebase/Analytics、CSV/Artisan 匯入、背景曲線比較、第二種實機 Driver 或 Generative/AI-generated runtime UI。
- **實證驗證優先**：不得只憑靜態閱讀或編譯宣告完成；送審前須附上實際執行的測試、Lint 或實機證據。不可用 mock 掩蓋 protocol parser 的真實 byte 行為。
- **設備與協定邊界**：
  - 裝置專屬參數（Slave / Register / scale / polling）放在 Device Profile / Driver；新增設備不應修改通用 Bluetooth transport 或 Modbus parser。
  - 若實機行為與 `docs/devices/OLOMO.md` 不符，保留 TX/RX HEX、描述差異並回報待更新處，不以猜測硬改繞過。
- **核心與可觀測性邊界**：
  - 單一 channel 缺值或錯誤不得直接終止整個 Roast Session。
  - RoR 資料不足時回傳 unavailable / warm-up，不製造假值。
  - 歷史 Session 須保存 Profile / channel snapshot，切換 active Profile 不得改變既有歷史紀錄。
  - Debug 資訊（連線狀態、last TX/RX HEX、CRC/error、Session/RoR/Event 狀態）屬正式功能，不可當作臨時程式碼移除。
- **Android / UI 準則**：
  - UI 維持 deterministic Jetpack Compose，不在 runtime 呼叫模型生成介面。
  - 避免因 Compose recomposition 或 rotation 重建重複 Bluetooth socket / Session；blocking I/O 不得跑在 main thread。
  - 不要求未使用的 Android 權限。

## 3. 驗證與回報

提交 PR 前執行（無 JDK 環境時於 PR 由 GitHub Actions `Android CI` 驗證）：

```bash
bash scripts/check-architecture-boundaries.sh
./gradlew :artisan-core:test :artisan-android:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug :app:lintDebug :artisan-android:lintDebug
git diff --check
```

完成任務回報須包含：實作摘要、修改檔案、測試方式與結果、驗收條件逐項狀態、尚未實機確認事項與 PR URL。
