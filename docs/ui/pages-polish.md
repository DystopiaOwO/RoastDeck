# 其他頁面 UI 優化 — 2026-09-19

## 手機回饋修正

- 工作區與歷史詳情的爐溫／豆溫固定同排；單位移到標籤下，數字依可用寬度調整，避免雙欄數值被截斷。
- 完成畫面獨立於工作區，實作在 `RoastCompleteScreen.kt`；以「本次烘焙成果」、摘要、完成曲線、事件與匯出呈現，移除即時溫度儀表與工作區操作列。
- 出豆仍為事件；出豆後主按鈕切換為「完成烘焙」，保存成功後進入成果頁。選單也可提前完成。
- 新版已安裝至 Samsung SM-S9280。實機完成 `UI-ROW-CHECK` 測試鍋：投豆 → 一爆 → 出豆 → 完成烘焙 → 成果頁，3 個事件、0 溫度樣本。原有紀錄保留。
- 最終建置成功，79 個單元測試通過，Lint 0 errors、9 warnings、1 information。尚未驗證真實溫度讀值。
- 實機截圖：[溫度同排](screenshots/pages-polish/phone-temperature-row.png)、[出豆後完成按鈕](screenshots/pages-polish/phone-finish-action.png)、[獨立成果頁](screenshots/pages-polish/phone-complete-result.png)。

延續首頁的 Warm Workshop 方向，將烘焙準備、工作區、完成頁、紀錄列表與詳情、設備監控及設定頁統一為清楚的資訊層級。保留原有烘焙、裝置、資料儲存與匯出 callbacks。

## 排版與美術

| 頁面 | 本輪調整 |
| --- | --- |
| 烘焙準備 | 豆名輸入獨立成卡；設備狀態與選擇入口合併成一組；開始烘焙維持主要動作。 |
| 烘焙工作區 | 精簡頁首；豆名、狀態、計時整合為摘要卡；一般尺寸並排，大字級改為直排；固定底部操作保留。 |
| 烘焙完成／回顧 | 優先呈現豆名、日期、時長與事件數；曲線前移；事件改為時間序列；技術資料維持可展開。 |
| 紀錄列表 | 日期、豆名、時長與事件數分層，整張紀錄可點；加入空紀錄引導。 |
| 設備監控 | 連線與設備摘要集中；設定、重新整理、診斷改為次要操作列；未選裝置時收起無效連線操作。 |
| 設定 | 外觀、設備設定檔、烘焙設定分組；選項加入勾選標記，沿用品牌強調色，窄螢幕與大字級自動直排。 |

共用 `ArtisanPage.kt` 提供頁框、頁首、操作列與選項組。暖白／暖灰底、陶土色重點、圓角和字級沿用既有 tokens；只有真正主要的操作使用實色按鈕。一般頁面的安全區放在捲動容器外，並加入鍵盤避讓。

## 驗證

- 執行 `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain`。
- 79 個單元測試通過，0 failures、0 errors；Lint 無 error，仍有既有警告（依賴版本、Composable／Modifier 慣例、備份設定、狀態型別、應用圖示）。
- Android API 36 模擬器 `artisan-art14-api36`，1080 × 1920、420 dpi：實際操作準備 → 開始 → 投豆 → 停止 → 完成 → 展開詳細資料，以及設定主題切換、歷史清單／詳情、設備頁。
- 480 dpi（360 dp）及 1.3 倍字級：設定直排及捲動、豆名輸入與鍵盤、開始／停止烘焙及工作區操作區實測。
- 本輪在模擬器建立 `PAGES-POLISH` 與 `PAGES-LARGE` 測試紀錄，均已停止；沒有溫度樣本。完成後恢復原密度、1.0 字級與跟隨系統主題，關閉本輪啟動的模擬器。
- 未測藍牙實機連線、真實溫度曲線、檔案選擇器匯出或對外分享；未在實體手機安裝。
- 截圖來自視覺調整完成的實際 APK；其後僅移除未使用的字串與 import，再執行完整建置檢查。

## 實際畫面

| 畫面 | 截圖 |
| --- | --- |
| 準備 | [淺色](screenshots/pages-polish/prep-light.png) · [大字級與鍵盤](screenshots/pages-polish/prep-keyboard-large.png) |
| 工作區 | [一般尺寸](screenshots/pages-polish/workspace-light.png) · [大字級](screenshots/pages-polish/workspace-large.png) |
| 完成與匯出區 | [摘要](screenshots/pages-polish/complete-light.png) · [事件與操作](screenshots/pages-polish/complete-actions-light.png) · [詳細資料](screenshots/pages-polish/details-expanded.png) |
| 紀錄 | [列表](screenshots/pages-polish/history-dark.png) · [詳情](screenshots/pages-polish/history-detail-dark.png) |
| 設備 | [深色](screenshots/pages-polish/device-dark.png) |
| 設定 | [淺色](screenshots/pages-polish/settings-light.png) · [深色](screenshots/pages-polish/settings-dark.png) · [大字級](screenshots/pages-polish/settings-large.png) |

## 修改範圍

本輪主要檔案為 `ArtisanAppScreens.kt`、`DeviceMonitorScreen.kt`、`ProfileScreen.kt`、`ArtisanComponents.kt`、新增 `ArtisanPage.kt` 與 `page_strings.xml`。上一輪首頁重做檔案保留。所有修改仍在 `codex/art-22` 本機工作目錄，未 commit、push 或建立 PR。
