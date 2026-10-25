package uk.dystopiaowo.artisanmobile

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import uk.dystopiaowo.artisanmobile.domain.OlomoDevice
import uk.dystopiaowo.artisanmobile.domain.RoastEventType
import uk.dystopiaowo.artisanmobile.domain.ReplayRoastDataSource
import uk.dystopiaowo.artisanmobile.domain.RoastSession
import uk.dystopiaowo.artisanmobile.domain.RoastStage
import uk.dystopiaowo.artisanmobile.transport.AndroidBluetoothDeviceRepository
import uk.dystopiaowo.artisanmobile.transport.BluetoothAccessException
import uk.dystopiaowo.artisanmobile.transport.BluetoothDeviceRepository
import uk.dystopiaowo.artisanmobile.transport.BluetoothPermissionController
import uk.dystopiaowo.artisanmobile.ui.RoastChartView

class MainActivity : Activity() {
    private lateinit var permissionController: BluetoothPermissionController
    private lateinit var deviceRepository: BluetoothDeviceRepository
    private lateinit var statusView: TextView
    private lateinit var deviceList: LinearLayout
    private lateinit var permissionButton: Button
    private lateinit var beanNameInput: EditText
    private lateinit var stageView: TextView
    private lateinit var actionButton: Button
    private lateinit var eventView: TextView
    private lateinit var replayReadingView: TextView
    private lateinit var replayButton: Button
    private lateinit var chartView: RoastChartView
    private var session = RoastSession()
    private val replaySource = ReplayRoastDataSource()
    private val replayHandler = Handler(Looper.getMainLooper())
    private var replayIndex = 0
    private var replaying = false
    private val replayTick = object : Runnable {
        override fun run() {
            if (!replaying) return
            if (replayIndex < replaySource.readings().lastIndex) {
                replayIndex += 1
                renderReplay()
                replayHandler.postDelayed(this, REPLAY_INTERVAL_MS)
            } else {
                replaying = false
                replayButton.text = "重新播放測試資料"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionController = BluetoothPermissionController(this)
        deviceRepository = AndroidBluetoothDeviceRepository(this, permissionController)
        setContentView(buildContentView())
        renderReplay()
        renderRoastSession()
        renderPermissionState()
    }

    override fun onResume() {
        super.onResume()
        if (::statusView.isInitialized) renderPermissionState()
    }

    private fun buildContentView(): View {
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(24))
        }
        scroll.addView(content)

        content.addView(TextView(this).apply {
            text = "Artisan Mobile"
            textSize = 28f
        })
        content.addView(TextView(this).apply {
            text = "OLOMO 烘焙流程"
            textSize = 16f
            setTextColor(Color.DKGRAY)
        })

        stageView = TextView(this).apply {
            textSize = 18f
            setPadding(0, dp(20), 0, dp(8))
        }
        content.addView(stageView)

        content.addView(TextView(this).apply {
            text = "豆子名稱（必填）"
            textSize = 14f
        })
        beanNameInput = EditText(this).apply {
            hint = "例如：衣索比亞 Guji Shakiso"
            setSingleLine(true)
            textSize = 16f
            setPadding(dp(12), dp(4), dp(12), dp(4))
            addTextChangedListener(SimpleTextWatcher { value ->
                session = session.withBeanName(value)
                renderRoastSession()
            })
        }
        content.addView(beanNameInput, LinearLayout.LayoutParams(-1, dp(52)))

        content.addView(TextView(this).apply {
            text = "示範曲線（未連接實體設備）"
            textSize = 14f
            setPadding(0, dp(16), 0, dp(6))
        })
        chartView = RoastChartView(this)
        chartView.readings = replaySource.readings().take(1)
        content.addView(chartView, LinearLayout.LayoutParams(-1, dp(270)))

        replayReadingView = TextView(this).apply {
            textSize = 14f
            setPadding(0, dp(8), 0, dp(4))
        }
        content.addView(replayReadingView)
        replayButton = Button(this).apply {
            text = "播放測試資料"
            setOnClickListener { toggleReplay() }
        }
        content.addView(replayButton)

        content.addView(TextView(this).apply {
            text = "曲線顯示"
            textSize = 16f
            setPadding(0, dp(14), 0, dp(4))
        })
        content.addView(buildCurveControls())

        actionButton = Button(this)
        content.addView(actionButton, LinearLayout.LayoutParams(-1, dp(54)))

        eventView = TextView(this).apply {
            textSize = 14f
            setPadding(0, dp(12), 0, dp(16))
        }
        content.addView(eventView)

        content.addView(TextView(this).apply {
            text = "Bluetooth 裝置"
            textSize = 20f
            setPadding(0, dp(12), 0, dp(8))
        })
        statusView = TextView(this).apply {
            textSize = 15f
            setPadding(0, 0, 0, dp(8))
        }
        content.addView(statusView)
        permissionButton = Button(this).apply {
            text = "授予 Bluetooth 權限"
            setOnClickListener { requestBluetoothPermissions() }
        }
        content.addView(permissionButton)
        content.addView(Button(this).apply {
            text = "重新整理已配對裝置"
            setOnClickListener { refreshDevices() }
        })
        content.addView(TextView(this).apply {
            text = "已配對的 OLOMO_ 裝置"
            textSize = 16f
            setPadding(0, dp(12), 0, dp(6))
        })
        deviceList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(deviceList)

        return scroll
    }

    private fun buildCurveControls(): LinearLayout {
        val controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val rows = listOf(
            listOf(RoastChartView.Curve.BT, RoastChartView.Curve.ET),
            listOf(RoastChartView.Curve.ROR, RoastChartView.Curve.DUTY),
        )
        rows.forEach { curves ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            curves.forEach { curve ->
                row.addView(CheckBox(this).apply {
                    text = curve.label
                    isChecked = curve != RoastChartView.Curve.DUTY
                    setOnCheckedChangeListener { _, checked ->
                        val selected = chartView.visibleCurves.toMutableSet()
                        if (checked) selected.add(curve) else selected.remove(curve)
                        chartView.visibleCurves = selected
                    }
                }, LinearLayout.LayoutParams(0, dp(48), 1f))
            }
            controls.addView(row)
        }
        return controls
    }

    private fun renderRoastSession() {
        if (!::stageView.isInitialized) return
        stageView.text = "目前狀態：${session.stage.displayName}"
        actionButton.text = when (session.stage) {
            RoastStage.READY -> "開始監看"
            RoastStage.MONITORING -> "開始記錄"
            RoastStage.RECORDING -> "投豆 Charge"
            RoastStage.ROASTING -> nextEventLabel()
            RoastStage.COMPLETED -> "重新開始"
        }
        actionButton.isEnabled = session.stage != RoastStage.READY || session.beanName.isNotBlank()
        actionButton.setOnClickListener { advanceSession() }
        eventView.text = when (session.stage) {
            RoastStage.READY -> "先輸入豆子名稱，再開始監看。"
            RoastStage.MONITORING -> "正在接收 ET／BT；按下「開始記錄」後才建立正式烘焙時間軸。"
            RoastStage.RECORDING -> "已開始記錄，請在實際投入豆子的同時記錄「投豆 Charge」。"
            RoastStage.ROASTING -> "已記錄：${session.events.joinToString("、") { it.type.displayName }}"
            RoastStage.COMPLETED -> "烘焙完成：${session.events.joinToString("、") { it.type.displayName }}"
        }
    }

    private fun toggleReplay() {
        if (replaying) {
            replaying = false
            replayHandler.removeCallbacks(replayTick)
            replayButton.text = "繼續播放測試資料"
            return
        }
        if (replayIndex >= replaySource.readings().lastIndex) replayIndex = 0
        replaying = true
        replayButton.text = "暫停重播"
        renderReplay()
        replayHandler.post(replayTick)
    }

    private fun renderReplay() {
        val readings = replaySource.readings()
        val current = readings[replayIndex]
        chartView.readings = readings.take(replayIndex + 1)
        replayReadingView.text = "重播 ${formatElapsed(current.elapsedSeconds)}　BT ${current.btCelsius.oneDecimal()}°C　ET ${current.etCelsius.oneDecimal()}°C　RoR ${current.btRor.oneDecimal()}°C/min" +
            (replaySource.eventAt(current.elapsedSeconds)?.let { "　· $it" } ?: "")
    }

    private fun advanceSession() {
        session = when (session.stage) {
            RoastStage.READY -> session.startMonitoring() ?: session
            RoastStage.MONITORING -> session.startRecording() ?: session
            RoastStage.RECORDING -> session.record(RoastEventType.CHARGE) ?: session
            RoastStage.ROASTING -> session.record(nextEventType()) ?: session
            RoastStage.COMPLETED -> session.reset()
        }
        if (session.stage == RoastStage.READY) beanNameInput.setText("")
        renderRoastSession()
    }

    private fun nextEventType(): RoastEventType = when (session.events.lastOrNull()?.type) {
        RoastEventType.CHARGE -> RoastEventType.DRY_END
        RoastEventType.DRY_END -> RoastEventType.FIRST_CRACK_START
        else -> RoastEventType.DROP
    }

    private fun nextEventLabel(): String = when (nextEventType()) {
        RoastEventType.DRY_END -> "記錄乾燥結束"
        RoastEventType.FIRST_CRACK_START -> "記錄一爆開始"
        RoastEventType.DROP -> "記錄下豆"
        RoastEventType.CHARGE -> "投豆 Charge"
    }

    private fun requestBluetoothPermissions() {
        val missing = permissionController.missingRuntimePermissions()
        if (missing.isEmpty()) renderPermissionState() else requestPermissions(missing, REQUEST_BLUETOOTH_PERMISSIONS)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_BLUETOOTH_PERMISSIONS) renderPermissionState()
    }

    private fun renderPermissionState() {
        val granted = permissionController.missingRuntimePermissions().isEmpty()
        permissionButton.visibility = if (granted) View.GONE else View.VISIBLE
        statusView.text = if (granted) "Bluetooth 權限已取得" else "需要 Android Bluetooth 權限才能列出已配對裝置"
        if (granted) refreshDevices() else showDevices(emptyList())
    }

    private fun refreshDevices() {
        try {
            showDevices(deviceRepository.listPairedOlomoDevices())
            statusView.text = "Bluetooth 權限已取得"
        } catch (error: BluetoothAccessException) {
            showDevices(emptyList())
            statusView.text = "無法讀取 Bluetooth：${error.message}"
        }
    }

    private fun showDevices(devices: List<OlomoDevice>) {
        deviceList.removeAllViews()
        if (devices.isEmpty()) {
            deviceList.addView(TextView(this).apply { text = "目前沒有已配對的 OLOMO_ 裝置" })
            return
        }
        devices.forEach { device ->
            deviceList.addView(TextView(this).apply {
                text = device.name
                textSize = 18f
                setPadding(0, dp(12), 0, dp(12))
            })
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun formatElapsed(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

    private fun Float.oneDecimal(): String = "%.1f".format(this)

    override fun onDestroy() {
        replaying = false
        replayHandler.removeCallbacks(replayTick)
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_BLUETOOTH_PERMISSIONS = 1001
        private const val REPLAY_INTERVAL_MS = 250L
    }
}
