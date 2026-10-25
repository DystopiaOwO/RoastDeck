package uk.dystopiaowo.artisanmobile.domain

import kotlin.math.cos
import kotlin.math.sin

class ReplayRoastDataSource : RoastDataSource {
    private val fixture = (0..60).map { index ->
        val seconds = index * 10
        val progress = index / 60f
        RoastReading(
            elapsedSeconds = seconds,
            etCelsius = 178f + progress * 46f + sin(index / 7f) * 2.5f,
            btCelsius = 42f + progress * 158f + cos(index / 6f) * 3.5f,
            etRor = 18f - progress * 9f + sin(index / 5f) * .8f,
            btRor = 22f - progress * 12f + cos(index / 8f) * 1.2f,
            dutyPercent = 82f - progress * 27f + sin(index / 4f) * 2f,
        )
    }

    override fun readings(): List<RoastReading> = fixture

    fun eventAt(elapsedSeconds: Int): String? = when {
        elapsedSeconds >= 600 -> "下豆 Drop"
        elapsedSeconds >= 500 -> "一爆開始 FCs"
        elapsedSeconds >= 270 -> "乾燥結束 Dry End"
        elapsedSeconds >= 60 -> "投豆 Charge"
        else -> null
    }
}
