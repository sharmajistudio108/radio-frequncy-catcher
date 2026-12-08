package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RadioStationDto(
    val stationuuid: String = "",
    val name: String = "",
    val url: String = "",
    val url_resolved: String = "",
    val homepage: String = "",
    val favicon: String = "",
    val tags: String = "",
    val country: String = "",
    val countrycode: String = "",
    val state: String = "",
    val language: String = "",
    val votes: Int = 0,
    val clickcount: Int = 0,
    val codec: String = "",
    val bitrate: Int = 0,
    val lastcheckok: Int = 1
)

@JsonClass(generateAdapter = true)
data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val faviconUrl: String = "",
    val country: String = "",
    val countryCode: String = "",
    val tags: String = "",
    val language: String = "",
    val codec: String = "MP3",
    val bitrate: Int = 128,
    val clicks: Int = 0,
    val isCustomUrl: Boolean = false
)

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}

data class RadioCategory(
    val key: String,
    val label: String,
    val countryCode: String? = null,
    val tag: String? = null
)

object RadioCatalog {
    val categories = listOf(
        RadioCategory(key = "india", label = "India FM", countryCode = "IN"),
        RadioCategory(key = "bollywood", label = "Bollywood", tag = "bollywood"),
        RadioCategory(key = "trending", label = "Global Top"),
        RadioCategory(key = "lofi", label = "Lo-Fi Chill", tag = "lofi"),
        RadioCategory(key = "news", label = "World News", tag = "news"),
        RadioCategory(key = "electronic", label = "Electronic", tag = "electronic"),
        RadioCategory(key = "jazz", label = "Jazz & Blues", tag = "jazz"),
        RadioCategory(key = "rock", label = "Rock", tag = "rock"),
        RadioCategory(key = "ambient", label = "Ambient", tag = "ambient"),
        RadioCategory(key = "sports", label = "Sports", tag = "sports")
    )
}
