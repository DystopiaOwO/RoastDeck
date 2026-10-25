package uk.dystopiaowo.artisanmobile.transport

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context

class AndroidBluetoothDeviceRepository(
    context: Context,
    private val permissionController: BluetoothPermissionController = BluetoothPermissionController(context),
) : BluetoothDeviceRepository {
    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter

    override fun listPairedOlomoDevices() = try {
        if (adapter == null) {
            throw BluetoothAccessException(BluetoothAccessException.Reason.BLUETOOTH_UNAVAILABLE)
        }
        if (!permissionController.hasConnectPermission()) {
            throw BluetoothAccessException(BluetoothAccessException.Reason.CONNECT_PERMISSION_MISSING)
        }
        OlomoDeviceFilter.filter(adapter.bondedDevices.map { it.name })
    } catch (error: BluetoothAccessException) {
        throw error
    } catch (error: SecurityException) {
        throw BluetoothAccessException(BluetoothAccessException.Reason.ACCESS_DENIED, error)
    }
}
