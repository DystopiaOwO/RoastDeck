# OLOMO Device Profile

OLOMO 是 Artisan Mobile 第一個實作與驗證的裝置 Profile，不代表 App 核心只能支援 OLOMO。

本文件只保存 OLOMO 專屬的辨識條件、Transport / Protocol 參數、Channel 定義與實機待確認事項。通用裝置架構見 [`../DEVICE_ARCHITECTURE.md`](../DEVICE_ARCHITECTURE.md)。

## 資料來源

目前規格來自：

- OLOMO / Artisan Windows 連線設定 PDF
- `artisan_olomo_211012.aset`
- Artisan 的 Modbus 裝置設定方式

以下會區分「已確認」與「待實機驗證」。

## Device matcher

Windows 原廠流程會搜尋名稱格式為：

```text
OLOMO_15XXXXX
```

已知裝置也有連字號名稱，例如 `OLOMO-15XXXXX`（X 代表數字）和 `OLOMO-1520008`。因此 OLOMO Profile 使用：

```text
namePrefix = OLOMO
```

作為自動辨識條件，涵蓋底線和連字號名稱。

這個 prefix 不得成為 App 全域 Bluetooth 裝置篩選條件；切換到其他 Device Profile 時，已配對裝置清單應使用該 Profile 的 matcher。

## Bluetooth

### 已確認

原廠 Windows 流程：

1. 搜尋 `OLOMO_15XXXXX`
2. PIN `1234` 配對
3. Windows 產生 `COMx`
4. Artisan Modbus 使用該 COM Port

### 待 Android 實機確認

上述行為高度符合 Bluetooth Classic SPP / RFCOMM。

v0.1 先嘗試標準 SPP UUID：

```text
00001101-0000-1000-8000-00805F9B34FB
```

若失敗，不自行猜其他私有 UUID；先保存 bonded-device UUID、exception 與實機資訊。

## Serial / Modbus

原 `.aset`：

```ini
[Modbus]
comport=COM14
baudrate=9600
bytesize=8
stopbits=1
parity=N
timeout=0.4
```

裝置 Profile 保留：

```text
9600 baud
8 data bits
No parity
1 stop bit
Timeout 0.4 s
Protocol: Modbus RTU
```

Android RFCOMM 不直接設定 UART baud rate，但這仍是原始裝置設定依據。

## Channels

原 `.aset`：

```ini
input1slave=1
input1register=4096
input1float=false
input1bcd=false
input1code=3
input1div=1
input1mode=C

input2slave=2
input2register=4096
input2float=false
input2bcd=false
input2code=3
input2div=1
input2mode=C
```

目前 Profile：

| Channel | Slave ID | Function | Register | Quantity | Format |
| --- | ---: | ---: | ---: | ---: | --- |
| 1 | 1 | `03` Read Holding Registers | `4096 / 0x1000` | 1 | UInt16 |
| 2 | 2 | `03` Read Holding Registers | `4096 / 0x1000` | 1 | UInt16 |

Request payload（不含 CRC）：

```text
Channel 1: 01 03 10 00 00 01
Channel 2: 02 03 10 00 00 01
```

CRC 必須由通用 Modbus RTU client 計算，不得由 OLOMO Driver hard-code 完整 request frame。

正常 FC03 response：

```text
SLAVE 03 02 DATA_HI DATA_LO CRC_LO CRC_HI
```

通用 Modbus parser 必須驗證 Slave ID、Function Code、Byte Count、Frame Length、CRC16 與 exception response。

## Scale

原設定 `input1div=1` / `input2div=1` 搭配廠商 Artisan 畫面顯示為 `1/10`。

v0.1 OLOMO Profile 暫定：

```text
scale = 0.1
```

例如可集中在 OLOMO profile / channel profile：

```kotlin
scale = 0.1
```

不要把 `/10` 寫進通用 Modbus parser。

第一次實機測試同時顯示 raw 與 scaled value，以室溫確認比例。

## BT / ET mapping

`artisan_olomo_211012.aset` 記錄的桌面 Artisan 輸入編號是：

```text
arduinoETChannel = 1
arduinoBTChannel = 2
input1slave = 1
input2slave = 2
```

2026-11-19 的 OLOMO 實機結論與這份設定檔相反：Slave 1 的探頭是豆溫，Slave 2 是環境溫。沒有自訂通道設定時，`artisan-android` 的 `defaultChannelSemanticRole` / `ChannelSemanticStore` 只對內建 OLOMO profile 使用這個預設：

```text
Channel 1 / Slave 1 = 豆溫（BT）
Channel 2 / Slave 2 = 環境溫／爐溫（ET）
```

設備監控頁的通道對應仍可把兩者對調。對調會同時保存兩個通道，避免只改一邊後另一邊掉成「其他」。`channel-semantic-mapping` 裡已經存下的角色不會因為這次預設改變而被改寫；已結束的烘焙紀錄沿用開始當下寫入的語意快照。其他 profile 仍不依通道順序猜測 BT／ET。

只存下一個 BT 或 ET 時，把該通道改成「其他」會把尚未存檔的另一側寫成當時的互補角色，避免缺的那一側改讀成新預設、把原本的 BT 吃掉。另一側已經有自己的鍵時，設成「其他」不會改它。

## Polling

原 Artisan profile：

```ini
Delay=3000
Oversampling=true
```

v0.1 OLOMO Profile：

```text
pollingIntervalMs = 3000
```

每次 sample：

```text
Read Slave 1
 ↓
wait response
 ↓
Read Slave 2
 ↓
wait response
 ↓
Create Sample
```

同一 RFCOMM stream 上的 Modbus transaction 必須序列化。

## Debug / Error handling

至少保留：

- device name / MAC
- active device profile
- connection state
- last TX / RX HEX
- response latency
- parsed slave / register
- raw / scaled value
- CRC result
- last error

至少處理：

- RFCOMM disconnect
- timeout
- incomplete frame
- wrong CRC
- wrong slave ID
- wrong function code
- wrong byte count
- Modbus exception response
- IOException

## 尚待確認

- Android 標準 SPP UUID 是否可直接建立 RFCOMM socket
- 裝置是否回報可用 UUID / service record
- `0.1` scale 是否與所有韌體版本一致
- 3000 ms 以下 polling 的穩定度
- 是否有額外 register（火力、風門、轉速等）可讀寫
- 是否可取得多通道 / 火力曲線 `.aset` 完整 register map

未實機確認前，不把推測當成 protocol guarantee。
