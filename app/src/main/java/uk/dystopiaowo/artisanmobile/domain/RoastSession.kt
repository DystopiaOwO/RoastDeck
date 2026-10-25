package uk.dystopiaowo.artisanmobile.domain

enum class RoastStage(val displayName: String) {
    READY("待機"),
    MONITORING("監看中"),
    RECORDING("記錄中"),
    ROASTING("烘焙中"),
    COMPLETED("已完成"),
}

enum class RoastEventType(val displayName: String) {
    CHARGE("投豆 Charge"),
    DRY_END("乾燥結束 Dry End"),
    FIRST_CRACK_START("一爆開始 FCs"),
    DROP("下豆 Drop"),
}

data class RoastEvent(
    val type: RoastEventType,
    val elapsedSeconds: Int,
)

data class RoastSession(
    val beanName: String = "",
    val stage: RoastStage = RoastStage.READY,
    val events: List<RoastEvent> = emptyList(),
) {
    fun withBeanName(value: String): RoastSession = copy(beanName = value)

    fun startMonitoring(): RoastSession? =
        if (stage == RoastStage.READY && beanName.isNotBlank()) copy(stage = RoastStage.MONITORING) else null

    fun startRecording(): RoastSession? =
        if (stage == RoastStage.MONITORING) copy(stage = RoastStage.RECORDING) else null

    fun record(eventType: RoastEventType): RoastSession? {
        val expected = when (stage) {
            RoastStage.RECORDING -> RoastEventType.CHARGE
            RoastStage.ROASTING -> when (events.lastOrNull()?.type) {
                RoastEventType.CHARGE -> RoastEventType.DRY_END
                RoastEventType.DRY_END -> RoastEventType.FIRST_CRACK_START
                RoastEventType.FIRST_CRACK_START -> RoastEventType.DROP
                else -> null
            }
            else -> null
        }
        if (eventType != expected) return null
        val nextStage = if (eventType == RoastEventType.DROP) RoastStage.COMPLETED else RoastStage.ROASTING
        return copy(stage = nextStage, events = events + RoastEvent(eventType, elapsedSeconds = 0))
    }

    fun reset(): RoastSession = RoastSession()
}
