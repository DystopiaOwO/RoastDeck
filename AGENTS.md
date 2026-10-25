# Artisan Mobile repository 規則

## Issue scope and context

- 開發工作以指定 Linear ART issue 與驗收條件為準；先讀 issue 與 blockers，只讀取本次涉及的架構、設備或 protocol 文件。需要時再查 README、ROADMAP 或 DEVICE_ARCHITECTURE，不要求每個任務預讀整套文件。
- 一個 ART issue 對應一個主要工作範圍；不要混入無關 refactor 或自行開始下一個 issue。
- 回報只列實際存在的 PR URL；尚無 PR 時不要求建立或補造連結。

## Architecture boundaries

- ART-1 至 ART-8 的設備路徑維持 Device Profile → Driver → Bluetooth RFCOMM Transport → Modbus RTU Client → Temperature Samples；ART-9 之後的 Roast Session、RoR、Events 與 History 消費標準化 samples，不直接依賴 OLOMO、Bluetooth、Modbus、register 或 chart/database implementation。
- OLOMO 是沒有有效儲存設定時的 factory default。設備識別與 register/scale/polling 放在 Profile/Driver，不把 OLOMO 條件塞入通用 transport/parser。
- 維持 deterministic Compose UI；除非 issue 明確涵蓋研究，不加入 runtime 模型生成 UI、雲端帳號、設備控制或未規劃設備。

## Device and protocol evidence

- 以 DEVICE_ARCHITECTURE 與相應 device 文件為準。尚未由真機確認的 Bluetooth Classic/SPP、UUID、slave mapping 與 scale 保持未驗證；不要用猜測修到「能跑」。
- 若實機與文件不符，保存 TX/RX HEX、錯誤與差異，再回報需要調整的假設。
- 通用 Modbus parser 不含 OLOMO register/scale；CRC 必須實際計算，錯誤與 timeout 要可觀察。

## Tests and completion

- 對本次修改的邏輯選擇直接相關的測試；release gate、測試失敗或未解疑慮再擴大驗證。純文件或呈現修改不要求重複性 unit tests。
- 無真機測試不代表設備行為已驗證。清楚分開 test/build、APK 安裝、真機證據與未完成的驗收條件。
- 回報實作摘要、修改檔案、相關測試結果、issue 驗收狀態與尚未真機確認事項；產生 APK 時提供 artifact 路徑。
