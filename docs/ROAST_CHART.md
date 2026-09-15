# 即時烘焙曲線

ART-10 的 `RoastChart` 是 Roast Session 上方的 presentation layer。它只消費
`RoastSessionSnapshot` 與 `RoastChartChannelDefinition`，不直接引用 Bluetooth、
Modbus、OLOMO 或 register。

## 語意 mapping

曲線定義由畫面 coordinator / Profile mapping 提供 `channelId`、顯示名稱與單位。
目前 OLOMO 的兩個 channel 尚未完成 ET / BT 實機確認，因此仍顯示
`Channel 1` / `Channel 2`；只有明確提供 `et` 或 `bt` 語意的 channel 才顯示
`環境溫度（ET）` / `豆溫（BT）`。圖表不依通道位置自行猜測。

## 時間軸與缺值

- X 軸使用 Session sample 的 `elapsedMillis`。
- Y 軸使用目前可用 reading 的溫度範圍，並留出基本上下邊界。
- 缺值、timeout 或 channel 缺席會保留該 sample 的 X 軸位置，並中斷該條
  曲線；不以零或前一筆資料偽造溫度。
- 最新 Session elapsed time 與各曲線目前 sample 的值會顯示在曲線區域。

## 長時間 Session

`RoastChartModelFactory` 將每個 series 限制在最多 600 個繪製點，同時保留
完整的 Session elapsed range、第一個點與最後一個點。原始 sample 仍由
`RoastSession` 管理，這個限制只作用於繪圖 presentation model。
