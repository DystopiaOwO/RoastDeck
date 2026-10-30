# 功能檢驗 — 2026-09-19

## 修正後複驗（20:39）

以下結果取代下方初次檢驗的對應問題狀態。

- 初始手机仍為舊 APK；已更新至修正版，安裝檔與本機 SHA-256 均為 `da11cb55e85b0554d3ece830e9181fe18cabacd4b9a335d9bdca45c777cb5a02`。
- **設備監控溫度同排：通過。** ET 與 BT 標籤同為 Y=1263；截圖 [設備頁](screenshots/pages-polish/recheck-device-row.png)。
- **自訂事件去重：通過。** 重新開啟原測試鍋 `QA-20260919`，`QA-NOTE` 僅顯示一次；原 4 個事件仍完整。[事件與匯出](screenshots/pages-polish/recheck-event-export.png)
- **無樣本匯出提示及停用：通過。** 中文說明顯示，保存、選擇儲存位置、分享三個可點擊節點均為 enabled=false。
- **新鍋完成與歷史回讀：通過。** 新增 `QA-FIX-CHECK`，從選單完成並進入獨立成果頁，歷史詳情回讀一致（5 秒、0 事件、0 樣本）。[成果頁](screenshots/pages-polish/recheck-complete.png)
- `assembleDebug`、79 個單元測試、`lintDebug` 通過；Lint 為 0 errors、9 warnings、1 information。`git diff --check` 無格式錯誤。
- 輕微視覺建議：停用的次要匯出列仍有陶土色箭頭，看起來仍像可用入口；功能停用本身已確認有效。
- 本輪未修改產品原始碼，保留已有資料，最後返回首頁。未測真實溫度資料、Bluetooth 連線／重連或含樣本的成功匯出。

## 結論

本輪實測範圍內沒有遇到阻斷烘焙、保存或恢復的問題。確認兩項介面問題；藍牙資料鏈與成功匯出仍未完成實機驗證。本輪未修改產品程式碼。

## 版本與環境

- Samsung SM-S9280，無線 ADB；目前本機 `codex/art-22` 未提交版本。
- 手機 base.apk 與本機 debug APK SHA-256 相同：`7864c4bfb6e9427be2c14a2b357a136ad796a4667edd96e0a13b109bcf1c5d2a`。
- `:app:testDebugUnitTest --rerun-tasks`：79 tests、0 failures、0 errors，BUILD SUCCESSFUL。
- 沒有在手機執行現有 SQLite instrumentation suite：它的 setup/teardown 會刪除正式名稱 `artisan-mobile.db`，不適合使用者已有資料的裝置。

## 實測結果

| 項目 | 結果與證據 |
| --- | --- |
| 空白豆名 | 開始烘焙按鈕的可點擊節點為 enabled=false。 |
| 新鍋與事件 | 建立 `QA-20260919`，投豆、自訂 `QA-NOTE`、一爆、出豆共 4 個事件。 |
| 進行中恢復 | 自訂事件加入後 force-stop，再啟動；首頁顯示恢復通知，繼續烘焙後投豆、自訂事件及計時仍存在。 |
| 完成與獨立成果頁 | 出豆後點完成烘焙；保存並切至「本次烘焙成果」，53 秒、4 個事件，沒有工作區操作列。 |
| 已完成持久化 | 再次 force-stop／啟動，歷史清單可開啟測試鍋；時長、事件數與完成頁一致。 |
| 溫度同排 | 工作區與歷史詳情的 ET、BT 標籤具有相同 Y 座標；沒有真實讀值。 |
| 主題 | 淺色跨 force-stop 保存成功；切換深色後再還原最初的跟隨系統。 |
| 設定檔匯入入口 | 開啟 Android DocumentsUI，取消後返回設定頁；未匯入或改動設定檔。 |
| 設備與診斷 | 顯示缺少 Bluetooth 權限、未選設備；診斷可展開／收合，系統返回鍵可回首頁。未授權、未連線或改動通道映射。 |
| 本機匯出、分享 | 測試鍋 0 samples，兩入口均顯示「無法建立 .alog：沒有 sample，無法建立 Artisan .alog」，未進入保存／分享面板。這是拒絕無樣本匯出的結果，不是成功匯出證據。 |

## 確認問題

1. **設備監控頁的 ET／BT 仍會上下排列。** `DeviceMonitorScreen.kt:161` 保留原雙欄寬度門檻，與已修改的工作區／歷史詳情不同；手機實際畫面已確認。
2. **自訂事件名稱重複顯示。** `addCustomRoastEvent` 同時將文字作為 label 與 note，而 `ArtisanAppScreens.kt:608` 直接再次顯示 note。`QA-NOTE` 在工作區、完成頁連續顯示兩次；事件數仍為 4，沒有觀察到重複儲存。

另有可改善文案：無樣本匯出錯誤出現英文 `sample`，且無法匯出時仍可點匯出按鈕。可改為清楚的繁體中文說明與可用條件提示。

## 尚未驗證

- Bluetooth 權限授予、裝置搜尋、連線、真實溫度／RoR、斷線重連。
- 含樣本的 .alog 寫入、資料夾保存及 Android 分享面板；匯出格式的 4 個單元測試通過，但不等同手機端端到端成功。
- 設定檔內容匯入、錯誤設定檔、設定檔切換與通道角色改動。
- SQLite instrumentation suite、儲存失敗重試、背景長時間記錄、旋轉與其他手機型號。

## 資料與證據

本輪僅新增一筆已完成測試鍋 `QA-20260919`（53 秒、4 個事件、0 溫度樣本），原有紀錄保留。手機最後回到首頁，主題已還原為跟隨系統。沒有向外部服務分享或上傳。

- [完成畫面](screenshots/pages-polish/qa-complete.png)
- [重開後歷史詳情](screenshots/pages-polish/qa-history-reopened.png)
