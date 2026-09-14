# Device Architecture

Artisan Mobile 不應綁定單一烘豆機、公板或廠商協議。專案核心目標是建立可擴充的行動版烘焙監控架構；OLOMO 只是第一個實作與驗證的裝置 Profile。

## 設計原則

核心層不得直接依賴裝置名稱、廠牌、MAC、Register 或特定配對名稱。

裝置差異應收斂在 Device Profile / Driver 中，例如：

- 如何辨識裝置
- 使用哪種 Transport
- 使用哪種 Protocol
- Protocol 參數
- Channel / Register 定義
- Scale / Unit
- Polling interval
- 裝置特有能力

## 目標分層

```text
UI
 ↓
ViewModel
 ↓
Roast / Device Session
 ↓
Roaster Device Driver
 ↓
Protocol Client
 ↓
Transport
```

### Transport

只處理連線與 raw bytes，例如：

- Bluetooth Classic RFCOMM / SPP
- BLE（未來）
- USB Serial（未來）
- TCP / WebSocket（未來）

Transport 不應知道 OLOMO、BT/ET、Modbus register 或溫度 scale。

### Protocol Client

只處理協議，例如：

- Modbus RTU
- 廠商私有 serial protocol
- WebSocket device protocol

Modbus client 不應知道某個 Slave/Register 代表豆溫或環境溫度。

### Device Profile / Driver

Device Profile 保存裝置定義；Driver 負責把 Profile、Protocol 與 Transport 組合成可讀取的裝置。

概念上可包含：

```kotlin
data class DeviceProfile(
    val id: String,
    val displayName: String,
    val transport: TransportProfile,
    val protocol: ProtocolProfile,
    val channels: List<ChannelProfile>,
    val pollingIntervalMs: Long,
)
```

裝置辨識條件也屬於 Profile，例如：

```text
OLOMO profile
name prefix: OLOMO_
transport: Bluetooth Classic SPP
protocol: Modbus RTU
```

但 `OLOMO_` 只能是 OLOMO Profile 的 matcher，不得成為整個 App 的 Bluetooth 裝置硬性篩選條件。

### Roast / Device Session

負責 App 層的連線狀態、選定裝置、sample stream 與錯誤狀態。

後續 Roast Engine 再處理：

- BT / ET semantic mapping
- RoR
- roast events
- roast state
- development metrics

## v0.1 策略

v0.1 仍以 OLOMO 實機完成第一條 end-to-end path：

```text
Android
 ↓
Bluetooth RFCOMM Transport
 ↓
Modbus RTU Client
 ↓
OLOMO Device Profile / Driver
 ↓
兩路溫度
```

但實作時必須滿足：

1. Bluetooth paired-device listing 不只顯示 `OLOMO_*`。
2. `OLOMO_*` 僅用於自動建議 OLOMO Profile。
3. Modbus RTU client 為通用模組。
4. OLOMO 的 Slave/Register/scale/polling 都放在 OLOMO Profile/Driver。
5. UI 不直接引用 OLOMO register 常數。
6. 新增下一種裝置時，原則上不需要修改 Modbus parser 或 Bluetooth transport。

## 第一個 Device Profile

第一個支援與驗證的裝置為 OLOMO，規格見：

[`devices/OLOMO.md`](devices/OLOMO.md)
