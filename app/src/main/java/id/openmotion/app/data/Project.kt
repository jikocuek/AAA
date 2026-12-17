package id.openmotion.app.data

data class Project(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val durationMs: Long,
    val createdAt: Long,
    val updatedAt: Long
)

data class Preset(val label: String, val ratio: String, val width: Int, val height: Int)

val Presets = listOf(
    Preset("Vertikal", "9:16", 1080, 1920),
    Preset("Lanskap", "16:9", 1920, 1080),
    Preset("Persegi", "1:1", 1080, 1080),
    Preset("Potret", "4:5", 1080, 1350),
    Preset("Sinematik", "21:9", 2560, 1080)
)
