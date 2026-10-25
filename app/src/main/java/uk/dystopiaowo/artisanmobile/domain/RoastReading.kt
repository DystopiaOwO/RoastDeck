package uk.dystopiaowo.artisanmobile.domain

data class RoastReading(
    val elapsedSeconds: Int,
    val etCelsius: Float,
    val btCelsius: Float,
    val etRor: Float,
    val btRor: Float,
    val dutyPercent: Float? = null,
)

interface RoastDataSource {
    fun readings(): List<RoastReading>
}
