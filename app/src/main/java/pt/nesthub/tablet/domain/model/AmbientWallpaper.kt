package pt.nesthub.tablet.domain.model

data class AmbientWallpaper(
    val id: String,
    val titlePt: String,
    val colorStops: List<Long>,
)

object AmbientWallpapers {
    const val AUTO = "auto"

    val builtIn: List<AmbientWallpaper> =
        listOf(
            AmbientWallpaper(
                id = AUTO,
                titlePt = "Automático (hora e tempo)",
                colorStops = emptyList(),
            ),
            AmbientWallpaper(
                id = "sunset",
                titlePt = "Entardecer",
                colorStops = listOf(0xFF1A0533, 0xFF5C2E7E, 0xFFE07A5F, 0xFFF4A261),
            ),
            AmbientWallpaper(
                id = "ocean",
                titlePt = "Oceano",
                colorStops = listOf(0xFF021B3A, 0xFF0B4F6C, 0xFF1B9AAA, 0xFF5FBFF9),
            ),
            AmbientWallpaper(
                id = "forest",
                titlePt = "Floresta",
                colorStops = listOf(0xFF0D1B0F, 0xFF1B4332, 0xFF2D6A4F, 0xFF95D5B2),
            ),
            AmbientWallpaper(
                id = "midnight",
                titlePt = "Noite estrelada",
                colorStops = listOf(0xFF000000, 0xFF0B0B1A, 0xFF1B1B3A, 0xFF3D3D6B),
            ),
            AmbientWallpaper(
                id = "warm",
                titlePt = "Quente suave",
                colorStops = listOf(0xFF2B2111, 0xFF5C4033, 0xFFBC6C25, 0xFFDDA15E),
            ),
        )

    fun byId(id: String): AmbientWallpaper? = builtIn.find { it.id == id }
}