package com.moussaid.ultra8k.model

const val APP_VERSION_LABEL = "vNATIVE1"

enum class PlaylistType(val label: String) {
    XTREAM("XTREAM-CODES-API"),
    M3U("M3U")
}

enum class MediaSection(val title: String) {
    LIVE("En direct"),
    MOVIES("Films"),
    SERIES("Séries"),
    SPORTS("Sports")
}

enum class StreamFormat(val label: String, val ext: String) {
    AUTO("Auto (TS ↔ HLS)", "ts"),
    TS("MPEG-TS (.ts)", "ts"),
    HLS("HLS (.m3u8)", "m3u8")
}

data class XtreamPlaylist(
    val id: String,
    val name: String,
    val type: PlaylistType = PlaylistType.XTREAM,
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val expDate: String = "",
    val status: String = ""
)

data class MediaCategory(
    val id: String,
    val name: String,
    val count: Int = 0
)

data class MediaItem(
    val id: String,
    val num: Int,
    val name: String,
    val categoryId: String,
    val iconUrl: String = "",
    val streamUrl: String = "",
    val fallbackUrl: String = "",
    val extension: String = "ts",
    val section: MediaSection = MediaSection.LIVE,
    val rating: String = "",
    val year: String = "",
    val plot: String = ""
)

data class SeriesEpisode(
    val id: String,
    val season: Int,
    val episodeNum: Int,
    val title: String,
    val streamUrl: String,
    val containerExtension: String = "mp4"
)

data class SubtitleSettings(
    val enabled: Boolean = false,
    val sizePt: Int = 16,
    val colorHex: Long = 0xFFFFFFFF,
    val backgroundHex: Long = 0x99000000
)

data class AppSettings(
    val streamFormat: StreamFormat = StreamFormat.AUTO,
    val subtitles: SubtitleSettings = SubtitleSettings()
)

data class CatalogData(
    val liveCategories: List<MediaCategory> = emptyList(),
    val liveItems: List<MediaItem> = emptyList(),
    val movieCategories: List<MediaCategory> = emptyList(),
    val movieItems: List<MediaItem> = emptyList(),
    val seriesCategories: List<MediaCategory> = emptyList(),
    val seriesItems: List<MediaItem> = emptyList(),
    val sportsCategories: List<MediaCategory> = emptyList(),
    val sportsItems: List<MediaItem> = emptyList(),
    val expDate: String = "",
    val accountStatus: String = ""
) {
    fun categoriesFor(section: MediaSection): List<MediaCategory> = when (section) {
        MediaSection.LIVE -> liveCategories
        MediaSection.MOVIES -> movieCategories
        MediaSection.SERIES -> seriesCategories
        MediaSection.SPORTS -> sportsCategories
    }

    fun itemsFor(section: MediaSection): List<MediaItem> = when (section) {
        MediaSection.LIVE -> liveItems
        MediaSection.MOVIES -> movieItems
        MediaSection.SERIES -> seriesItems
        MediaSection.SPORTS -> sportsItems
    }
}

data class PlayerRequest(
    val title: String,
    val section: MediaSection,
    val primaryUrl: String,
    val fallbackUrl: String = "",
    val logoUrl: String = "",
    val queue: List<MediaItem> = emptyList(),
    val currentIndex: Int = 0
)

sealed interface AppScreen {
    data object Splash : AppScreen
    data object Playlist : AppScreen
    data object Home : AppScreen
    data class Catalog(val section: MediaSection) : AppScreen
    data class Player(val request: PlayerRequest) : AppScreen
    data object Settings : AppScreen
}
