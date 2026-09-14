package uk.dystopiaowo.artisanmobile.transport

import uk.dystopiaowo.artisanmobile.domain.OlomoDevice

interface BluetoothDeviceRepository {
    @Throws(BluetoothAccessException::class)
    fun listPairedOlomoDevices(): List<OlomoDevice>
}

class BluetoothAccessException(
    val reason: Reason,
    cause: Throwable? = null,
) : Exception(reason.message, cause) {
    enum class Reason(val message: String) {
        BLUETOOTH_UNAVAILABLE("此手機不支援 Bluetooth"),
        CONNECT_PERMISSION_MISSING("尚未取得 Bluetooth 連線權限"),
        ACCESS_DENIED("Bluetooth 存取被拒絕"),
    }
}
