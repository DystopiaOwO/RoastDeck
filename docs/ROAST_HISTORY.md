# 烘焙歷史與歷史曲線

ART-14 提供本機已完成 Roast Session 的清單與單筆檢視。畫面只透過
`RoastHistoryViewModel` 使用 `RoastSessionRepository`，不直接依賴檔案路徑或
`RoastSessionFileRepository`；歷史頁也不建立 Bluetooth、Modbus 或 Device
Driver 連線。

## 保存與載入流程

```text
停止即時 Roast Session
  ↓ best-effort save（背景 executor）
RoastSessionRepository
  ↓ app internal files /roast-sessions
History list（下次啟動重新 list）
  ↓ 選擇 Session
History detail（離線重建 chart / RoR / events）
```

停止 Session 後由 App 組成 `RoastSessionRecord`，保存 session id、completed
snapshot、Profile id/revision、channel metadata、samples 與事件；檔案寫入在
背景執行，不阻塞主執行緒。ART-13 repository 的失敗結果只會顯示保存失敗通知，
不會讓已停止或正在進行的即時流程崩潰。

## 歷史清單

每筆清單至少顯示：

- 開始日期與時間
- 烘焙時長
- 保存的 Profile id
- 保存的 channel id 摘要

空資料顯示明確的空狀態；讀取錯誤顯示錯誤狀態並保留重新整理操作。

## 單筆檢視

詳情頁使用保存的 channel snapshot 建立 ET / BT（或其他 channel）圖表定義，
不查詢目前 Registry。因此即使原 Profile 已刪除、切換或版本不同，仍可顯示
原本的 Profile revision、channel、samples 與完整歷史曲線。

RoR 不從檔案讀取衍生 point，而是把保存的 samples 傳給 ART-11 calculator
重新計算。事件使用保存的 event type、elapsed time、note 與 temperature
snapshot 顯示。部分 channel 缺值會沿用 chart 的 gap 行為；沒有事件或無法
產生 RoR 時顯示對應空狀態。

ART-14 不包含多曲線比較、動畫播放、sample 編輯、匯出或雲端同步。
