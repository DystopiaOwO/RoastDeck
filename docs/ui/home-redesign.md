# ART-22 首頁視覺重做

2026-09-19，依使用者要求重做首頁排版，延續 Warm Workshop。起點：676f5b6。

## 視覺與資訊層級

- 品牌區：serif artisan 字標、繁體中文副標與獨立設定入口。
- 主區：以既有 accent／onPrimary 組成烘焙入口，咖啡豆線條符號、醒目標題與箭頭建立主次。整個區域可點擊，沒有再疊一個滿寬按鈕。
- 次要入口：設備與烘焙紀錄的雙欄導航；寬度小於 360 dp 或字級超過 1.2 時改單欄。
- 頁尾：真正的連線狀態與目前設定檔；不能用存在設備名稱推論已連線。
- 待機顯示開始烘焙；RUNNING 顯示豆名／繼續烘焙；STOPPED 顯示上一鍋已完成。保留復原／保存警告。
- 沿用主題、間距、圓角，文字移至 home_strings.xml。符號是 Compose Canvas 繪製的裝飾向量，不載入遠端素材。

HomeDestination 是僅屬首頁的導航容器，不取代 ArtisanAction、ArtisanDeviceRow 或共用資料卡，也不新增 transport／持久化邏輯。

## 本次檔案

- ArtisanHomeScreen.kt：新版首頁、首頁導航容器與裝飾線條符號。
- ArtisanAppScreens.kt：移出原本的 HomeScreen，其他頁面不變。
- ArtisanAppActivity.kt：兩個首頁呼叫處傳入現有 monitorState.connectionState。
- values/home_strings.xml：首頁文案。

## 驗證

- `:app:assembleDebug`：成功。
- `:app:testDebugUnitTest`：79 tests，0 failures，0 errors，0 skipped。
- `:app:lintDebug`：成功，0 errors；整個專案 9 warnings、1 information，新首頁與字串檔沒有 lint finding。
- `git diff --check`：通過。
- 既有 artisan-art14-api36 模擬器安裝新的 debug APK，實際走過開始／準備、設定、設備監控、烘焙紀錄、返回首頁與繼續烘焙。
- 以 HOME-REDESIGN 建立模擬器本機零樣本測試鍋，驗證 RUNNING 與 STOPPED 首頁；未接實體設備，未匯出或分享。
- 411 dp、字級 1.0：Light／Dark。360 dp、字級 1.3：進行中 Dark、完成 Light，確認單欄及可捲動到頁尾。
- 模擬器密度、字級恢復為 420 dpi／1.0，主題回到跟隨系統；實體手機未安裝／操作。
- 尚未涵蓋真實設備連線、平板、所有極端豆名、TalkBack 與硬體曲線。

## 執行截圖

![Light](screenshots/home-redesign/home-light.png)

![Dark](screenshots/home-redesign/home-dark.png)

![進行中](screenshots/home-redesign/home-running-dark.png)

![360 dp 大字級](screenshots/home-redesign/home-narrow-large.png)

![360 dp 大字級下方入口](screenshots/home-redesign/home-narrow-large-bottom.png)

![完成狀態](screenshots/home-redesign/home-completed-dark.png)

![360 dp 大字級 Light](screenshots/home-redesign/home-completed-large-light.png)
