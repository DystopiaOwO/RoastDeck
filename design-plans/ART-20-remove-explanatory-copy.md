# ART-20：移除 UI 內的實作說明文字

## 目標

讓手機畫面只呈現使用者在當下需要做決定或查看的資訊；資料保存、時間基準、`.alog` 產生規則與 SQLite 架構說明移回文件或除錯詳細頁。

## 已確認問題

`app/src/main/java/uk/dystopiaowo/artisanmobile/ui/app/ArtisanAppScreens.kt` 在多個主要頁面把 supporting text 當成產品說明使用，例如：

- 首頁：說明主選單如何分工。
- 烘焙準備：說明 bean name 會如何保存，以及開始前要確認哪些項目。
- 烘焙工作區：說明 channel 缺值、App Session timebase、Android Back 行為。
- 烘焙完成／歷史：說明 SQLite、sample timeline 與 `.alog` 產生規則。
- 詳細資料：以「第二層／第三層」說明資料架構。

這些文字在窄螢幕上造成重複標題、拉長頁面，且把開發備註誤當成操作指引。

## 修正規則

1. 一般頁面的 `ArtisanSection` 預設不傳 `supportingText`。
2. 只有以下情況保留輔助文字：
   - 使用者必須採取行動才能排除的錯誤或權限問題。
   - 空狀態需要說明下一步。
   - 匯出失敗或保存失敗，需要告知重試方式。
3. `Session`、`Profile`、`Elapsed`、`channel`、`raw`、`timebase`、`metadata`、`sample timeline` 等實作詞彙不出現在一般主要流程；改成繁體中文操作文字，必要的原始欄位只放在詳細／除錯區。
4. 必要資料仍保留，但以資料本身呈現，不再附加架構解釋。例如保留「設定檔：OLOMO」，移除「第三層：完整 Profile / channel snapshot…」。
5. 事件、曲線與匯出功能的行為契約寫在 `docs/`，不在畫面重複宣告。

## 驗收

- Home、Roast Prep、Roast Workspace、Roast Complete、History List、History Detail、Settings 的正常狀態不再出現上述架構解釋句。
- Light／Dark 兩種主題都只保留標題、狀態、資料與操作按鈕。
- 錯誤、空狀態、匯出失敗仍有清楚的下一步提示。
- 既有 SQLite、session recovery、完整 sample timeline 與 `.alog` 行為不變。
- 重新產生 runtime screenshots，確認頁面高度與資訊層級收斂。
